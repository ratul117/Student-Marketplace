package com.marketplace.marketplace_web.chat;

import com.marketplace.marketplace_web.product.Product;
import com.marketplace.marketplace_web.product.ProductRepository;
import com.marketplace.marketplace_web.user.UserRepository;
import com.marketplace.marketplace_web.media.CloudinaryStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Controller
@RequestMapping("/messages")
public class MessageController {
    private final JdbcTemplate jdbc;
    private final ProductRepository products;
    private final UserRepository users;
    private final Path uploads;
    private final CloudinaryStorageService cloudinaryStorage;
    public MessageController(JdbcTemplate jdbc,ProductRepository products,UserRepository users,CloudinaryStorageService cloudinaryStorage,@Value("${marketplace.uploads-dir:./data/uploads}")String dir){this.jdbc=jdbc;this.products=products;this.users=users;this.cloudinaryStorage=cloudinaryStorage;this.uploads=Paths.get(dir).toAbsolutePath().normalize();}

    @GetMapping
    public String inbox(Authentication auth,Model model){
        String email=auth.getName();
        model.addAttribute("me",email);
        String sql = """
                select product_id,product_name,image_path,message,created_at,sender_email,recipient_email,
                       other_email,other_name,other_id,unread_count
                from (
                    select m.product_id,p.name product_name,p.image_path,m.message,m.created_at,
                           m.sender_email,m.recipient_email,
                           case when lower(m.sender_email)=lower(?) then m.recipient_email else m.sender_email end other_email,
                           coalesce(u.name,'Student') other_name,u.id other_id,
                           sum(case when lower(m.recipient_email)=lower(?) and m.is_read=false then 1 else 0 end)
                               over(partition by m.product_id, case when lower(m.sender_email)=lower(?) then m.recipient_email else m.sender_email end) unread_count,
                           row_number() over(partition by m.product_id,
                               case when lower(m.sender_email)=lower(?) then m.recipient_email else m.sender_email end
                               order by m.id desc) row_num
                    from chat_messages m join products p on p.id=m.product_id
                    left join users u on lower(u.email)=lower(case when lower(m.sender_email)=lower(?) then m.recipient_email else m.sender_email end)
                    where lower(m.sender_email)=lower(?) or lower(m.recipient_email)=lower(?)
                ) recent where row_num=1 order by created_at desc
                """;
        model.addAttribute("threads",jdbc.queryForList(sql,email,email,email,email,email,email,email));
        return "messages";
    }

    @GetMapping("/{productId}")
    public String thread(@PathVariable long productId,@RequestParam(required=false) Long buyerId,Authentication auth,Model model,RedirectAttributes flash){
        Product product=products.findById(productId).orElse(null); if(product==null){flash.addFlashAttribute("notice","Listing not found.");return "redirect:/messages";}
        String me=auth.getName(), other;
        if(product.getSellerEmail().equalsIgnoreCase(me)) {
            if(buyerId!=null){other=users.findById(buyerId).map(u->u.getEmail()).orElse(null);if(other!=null&&jdbc.queryForObject("select count(*) from chat_messages where product_id=? and ((lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)) or (lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)))",Integer.class,productId,me,other,other,me)==0)other=null;}
            else other=jdbc.query("select case when lower(sender_email)=lower(?) then recipient_email else sender_email end as other_email from chat_messages where product_id=? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?)) order by id desc limit 1",rs->rs.next()?rs.getString(1):null,me,productId,me,me);
            if(other==null){flash.addFlashAttribute("notice","No buyer has messaged about this listing yet.");return "redirect:/my-products";}
        } else other=product.getSellerEmail();
        if(isBlocked(me,other)){flash.addFlashAttribute("notice","This conversation is currently unavailable.");return "redirect:/messages";}
        touchPresence(me);
        jdbc.update("update chat_messages set is_read=true,read_receipt_sent=? where product_id=? and lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)",readReceiptsEnabled(me),productId,other,me);
        model.addAttribute("product",product); model.addAttribute("me",me); model.addAttribute("isSeller",product.getSellerEmail().equalsIgnoreCase(me));
        model.addAttribute("myName",users.findByEmailIgnoreCase(me).map(u->u.getName()).orElse("You"));
        model.addAttribute("otherName",users.findByEmailIgnoreCase(other).map(u->u.getName()).orElse("Student"));
        model.addAttribute("otherStatusVisible",onlineVisible(other));
        model.addAttribute("otherOnline",onlineVisible(other)&&currentlyOnline(other));
        model.addAttribute("otherId",users.findByEmailIgnoreCase(other).map(u->u.getId()).orElse(0L));
        model.addAttribute("messages",jdbc.queryForList("select m.id,m.sender_email,m.recipient_email,m.message,m.message_type,m.attachment_path,m.offer_amount,m.created_at,m.read_receipt_sent,u.name sender_name from chat_messages m left join users u on lower(u.email)=lower(m.sender_email) where m.product_id=? and ((lower(m.sender_email)=lower(?) and lower(m.recipient_email)=lower(?)) or (lower(m.sender_email)=lower(?) and lower(m.recipient_email)=lower(?))) order by m.id",productId,me,other,other,me));
        model.addAttribute("latestMessageId",jdbc.queryForObject("select coalesce(max(id),0) from chat_messages where product_id=? and ((lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)) or (lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)))",Long.class,productId,me,other,other,me));
        model.addAttribute("updatesUrl","/messages/"+productId+"/updates"+(product.getSellerEmail().equalsIgnoreCase(me)?"?buyerId="+model.getAttribute("otherId"):""));
        model.addAttribute("presenceUrl","/messages/"+productId+"/presence"+(product.getSellerEmail().equalsIgnoreCase(me)?"?buyerId="+model.getAttribute("otherId"):""));
        model.addAttribute("blocked",false); return "chat/thread";
    }

    @GetMapping("/{productId}/updates")
    @ResponseBody
    public List<Map<String,Object>> updates(@PathVariable long productId,@RequestParam(required=false)Long buyerId,
                                             @RequestParam(defaultValue="0")long afterId,Authentication auth){
        Product product=products.findById(productId).orElse(null);
        if(product==null)return List.of();
        String me=auth.getName(),other;
        if(product.getSellerEmail().equalsIgnoreCase(me)){
            if(buyerId==null)return List.of();
            other=users.findById(buyerId).map(u->u.getEmail()).orElse(null);
            if(!conversationExists(productId,me,other))return List.of();
        }else other=product.getSellerEmail();
        if(other==null||isBlocked(me,other))return List.of();
        touchPresence(me);
        jdbc.update("update chat_messages set is_read=true,read_receipt_sent=? where product_id=? and lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)",readReceiptsEnabled(me),productId,other,me);
        String sql="select m.id,m.sender_email,m.message,m.attachment_path,m.offer_amount,m.created_at,m.read_receipt_sent,u.name sender_name from chat_messages m left join users u on lower(u.email)=lower(m.sender_email) where m.product_id=? and m.id>? and ((lower(m.sender_email)=lower(?) and lower(m.recipient_email)=lower(?)) or (lower(m.sender_email)=lower(?) and lower(m.recipient_email)=lower(?))) order by m.id";
        List<Map<String,Object>> result=jdbc.query(sql,(rs,row)->{
            Map<String,Object> item=new LinkedHashMap<>();
            item.put("id",rs.getLong("id")); item.put("senderEmail",rs.getString("sender_email"));
            item.put("senderName",rs.getString("sender_name")); item.put("message",rs.getString("message"));
            item.put("attachmentPath",rs.getString("attachment_path")); item.put("offerAmount",rs.getBigDecimal("offer_amount"));
            item.put("readReceiptSent",rs.getBoolean("read_receipt_sent"));
            java.sql.Timestamp created=rs.getTimestamp("created_at"); item.put("createdAt",created==null?"":created.toInstant().toString());
            return item;
        },productId,afterId,me,other,other,me);
        if(readReceiptsEnabled(other))result.addAll(jdbc.query("select id from chat_messages where product_id=? and lower(sender_email)=lower(?) and lower(recipient_email)=lower(?) and read_receipt_sent=true order by id desc limit 50",(rs,row)->Map.<String,Object>of("type","READ_RECEIPT","id",rs.getLong(1)),productId,me,other));
        return result;
    }

    @GetMapping("/{productId}/presence")
    @ResponseBody
    public Map<String,Object> presence(@PathVariable long productId,@RequestParam(required=false)Long buyerId,Authentication auth){
        Product product=products.findById(productId).orElse(null);if(product==null)return Map.of("visible",false,"online",false);
        String me=auth.getName(),other;
        if(product.getSellerEmail().equalsIgnoreCase(me)){
            if(buyerId==null)return Map.of("visible",false,"online",false);
            other=users.findById(buyerId).map(u->u.getEmail()).orElse(null);
            if(!conversationExists(productId,me,other))return Map.of("visible",false,"online",false);
        }else other=product.getSellerEmail();
        if(other==null||isBlocked(me,other))return Map.of("visible",false,"online",false);
        touchPresence(me);boolean visible=onlineVisible(other);
        Long last=visible?jdbc.queryForObject("select coalesce(max(last_seen_epoch),0) from chat_presence where lower(email)=lower(?)",Long.class,other):0L;
        return Map.of("visible",visible,"online",visible&&last!=null&&last>System.currentTimeMillis()/1000-90);
    }

    @PostMapping("/{productId}")
    public String send(@PathVariable long productId,@RequestParam(required=false)Long buyerId,@RequestParam(defaultValue="")String message,@RequestParam(required=false)String offer,
                       @RequestParam(required=false)MultipartFile photo,Authentication auth,RedirectAttributes flash){
        Product product=products.findById(productId).orElse(null); if(product==null)return "redirect:/messages";
        String me=auth.getName(); String other;
        if(product.getSellerEmail().equalsIgnoreCase(me)) other=buyerId==null?jdbc.query("select case when lower(sender_email)=lower(?) then recipient_email else sender_email end from chat_messages where product_id=? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?)) order by id desc limit 1",rs->rs.next()?rs.getString(1):null,me,productId,me,me):users.findById(buyerId).map(u->u.getEmail()).orElse(null);
        else other=product.getSellerEmail();
        if(product.getSellerEmail().equalsIgnoreCase(me)&&!conversationExists(productId,me,other)){flash.addFlashAttribute("notice","Conversation with this buyer was not found.");return "redirect:/messages";}
        if(other==null||isBlocked(me,other)){flash.addFlashAttribute("notice","You cannot send a message in this conversation.");return "redirect:/messages";}
        String attachment=null;
        try { if(photo!=null&&!photo.isEmpty()) attachment=saveImage(photo); }
        catch(IllegalArgumentException|java.io.IOException ex){flash.addFlashAttribute("notice",ex.getMessage());return "redirect:/messages/"+productId;}
        String clean=message.trim(); if(clean.length()>2000) clean=clean.substring(0,2000);
        java.math.BigDecimal amount=null; if(offer!=null&&!offer.isBlank())try{amount=new java.math.BigDecimal(offer);if(amount.signum()<=0||amount.scale()>2)throw new NumberFormatException();}catch(NumberFormatException e){flash.addFlashAttribute("notice","Enter a valid offer amount.");return "redirect:/messages/"+productId;}
        if(clean.isBlank()&&amount==null&&attachment==null){flash.addFlashAttribute("notice","Add a message, price offer, or photo.");return "redirect:/messages/"+productId;}
        String kind=amount!=null?"OFFER":"TEXT";
        jdbc.update("insert into chat_messages(product_id,sender_email,recipient_email,message,message_type,attachment_path,offer_amount) values (?,?,?,?,?,?,?)",productId,me,other,clean.isBlank()?(amount==null?"Photo":"Price offer"):clean,kind,attachment,amount);
        String senderName=users.findByEmailIgnoreCase(me).map(u->u.getName()).orElse("A student");
        jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) select email,?,?,?,? from users where lower(email)=lower(?) and message_notifications_enabled=true", "NEW_MESSAGE",productId,product.getName(),senderName+" sent you a message about "+product.getName()+".",other);
        return "redirect:/messages/"+productId;
    }

    @PostMapping("/{productId}/block")
    public String block(@PathVariable long productId,@RequestParam(required=false)Long buyerId,Authentication auth,RedirectAttributes flash){
        Product product=products.findById(productId).orElse(null); if(product==null)return "redirect:/messages";
        String me=auth.getName(),other=product.getSellerEmail().equalsIgnoreCase(me)?null:product.getSellerEmail();
        if(other==null) other=buyerId==null?jdbc.query("select case when lower(sender_email)=lower(?) then recipient_email else sender_email end from chat_messages where product_id=? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?)) order by id desc limit 1",rs->rs.next()?rs.getString(1):null,me,productId,me,me):users.findById(buyerId).map(u->u.getEmail()).orElse(null);
        if(product.getSellerEmail().equalsIgnoreCase(me)&&!conversationExists(productId,me,other)){flash.addFlashAttribute("notice","Conversation with this buyer was not found.");return "redirect:/messages";}
        if(other!=null&&!other.equalsIgnoreCase(me)) jdbc.update("merge into user_blocks(blocker_email,blocked_email) key(blocker_email,blocked_email) values (?,?)",me,other);
        flash.addFlashAttribute("notice","User blocked."); return "redirect:/messages";
    }

    @PostMapping("/{productId}/report")
    public String report(@PathVariable long productId,@RequestParam(required=false)Long buyerId,@RequestParam(defaultValue="Other safety concern")String reason,
                         @RequestParam(defaultValue="")String details,Authentication auth,RedirectAttributes flash){
        Product product=products.findById(productId).orElse(null); if(product==null)return "redirect:/messages";
        String me=auth.getName(),other=product.getSellerEmail().equalsIgnoreCase(me)?null:product.getSellerEmail();
        if(other==null) other=buyerId==null?jdbc.query("select case when lower(sender_email)=lower(?) then recipient_email else sender_email end from chat_messages where product_id=? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?)) order by id desc limit 1",rs->rs.next()?rs.getString(1):null,me,productId,me,me):users.findById(buyerId).map(u->u.getEmail()).orElse(null);
        if(product.getSellerEmail().equalsIgnoreCase(me)&&!conversationExists(productId,me,other)){flash.addFlashAttribute("notice","Conversation with this buyer was not found.");return "redirect:/messages";}
        if(other!=null&&!other.equalsIgnoreCase(me)) jdbc.update("insert into user_reports(reporter_email,reported_email,product_id,reason,details) values (?,?,?,?,?)",me,other,productId,reason,details.substring(0,Math.min(details.length(),3000)));
        flash.addFlashAttribute("notice","Conversation report sent to the admin."); return "redirect:/messages";
    }

    private boolean isBlocked(String first,String second){return jdbc.queryForObject("select count(*) from user_blocks where (lower(blocker_email)=lower(?) and lower(blocked_email)=lower(?)) or (lower(blocker_email)=lower(?) and lower(blocked_email)=lower(?))",Integer.class,first,second,second,first)>0;}
    private boolean readReceiptsEnabled(String email){Boolean enabled=jdbc.queryForObject("select share_read_receipts from users where lower(email)=lower(?)",Boolean.class,email);return Boolean.TRUE.equals(enabled);}
    private boolean onlineVisible(String email){Boolean enabled=jdbc.queryForObject("select show_online_status from users where lower(email)=lower(?)",Boolean.class,email);return Boolean.TRUE.equals(enabled);}
    private boolean currentlyOnline(String email){Long last=jdbc.queryForObject("select coalesce(max(last_seen_epoch),0) from chat_presence where lower(email)=lower(?)",Long.class,email);return last!=null&&last>System.currentTimeMillis()/1000-90;}
    private void touchPresence(String email){long now=System.currentTimeMillis()/1000;int changed=jdbc.update("update chat_presence set last_seen_epoch=? where lower(email)=lower(?)",now,email);if(changed==0)try{jdbc.update("insert into chat_presence(email,last_seen_epoch) values (?,?)",email,now);}catch(org.springframework.dao.DuplicateKeyException ignored){jdbc.update("update chat_presence set last_seen_epoch=? where lower(email)=lower(?)",now,email);}}
    private boolean conversationExists(long productId,String first,String second){return second!=null&&jdbc.queryForObject("select count(*) from chat_messages where product_id=? and ((lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)) or (lower(sender_email)=lower(?) and lower(recipient_email)=lower(?)))",Integer.class,productId,first,second,second,first)>0;}
    private String saveImage(MultipartFile file)throws java.io.IOException{
        String type=file.getContentType()==null?"":file.getContentType().toLowerCase(Locale.ROOT);
        if(!List.of("image/jpeg","image/png","image/webp").contains(type)||file.getSize()>5*1024*1024)throw new IllegalArgumentException("Choose a JPG, PNG, or WEBP image under 5 MB.");
        if(cloudinaryStorage.isConfigured())return cloudinaryStorage.upload(file,"student-marketplace/chat","image");
        Files.createDirectories(uploads);String ext=type.equals("image/png")?".png":type.equals("image/webp")?".webp":".jpg";String name=UUID.randomUUID()+ext;Path target=uploads.resolve(name).normalize();if(!target.startsWith(uploads))throw new IllegalArgumentException("Invalid file path.");file.transferTo(target);return "/uploads/"+name;
    }
}
