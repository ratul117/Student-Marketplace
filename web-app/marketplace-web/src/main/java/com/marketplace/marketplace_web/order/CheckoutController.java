package com.marketplace.marketplace_web.order;

import com.marketplace.marketplace_web.product.Product;
import com.marketplace.marketplace_web.product.ProductRepository;
import com.marketplace.marketplace_web.user.UserRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Controller
public class CheckoutController {
    private final ProductRepository products;
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final HttpClient paymentHttp=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final String sslStoreId,sslStorePassword,paymentBaseUrl;
    private static final String SSL_SESSION_URL="https://sandbox.sslcommerz.com/gwprocess/v4/api.php";
    private static final String SSL_VALIDATE_URL="https://sandbox.sslcommerz.com/validator/api/validationserverAPI.php";
    public CheckoutController(ProductRepository products,UserRepository users,JdbcTemplate jdbc,JsonMapper json,
                              @Value("${SSLCOMMERZ_STORE_ID:}")String sslStoreId,
                              @Value("${SSLCOMMERZ_STORE_PASSWORD:}")String sslStorePassword,
                              @Value("${MARKETPLACE_PUBLIC_URL:http://localhost:8080}")String paymentBaseUrl){
        this.products=products;this.users=users;this.jdbc=jdbc;this.json=json;
        this.sslStoreId=sslStoreId==null?"":sslStoreId.trim();this.sslStorePassword=sslStorePassword==null?"":sslStorePassword.trim();
        this.paymentBaseUrl=paymentBaseUrl==null?"http://localhost:8080":paymentBaseUrl.replaceAll("/+$","");
    }

    @GetMapping("/checkout/{id}")
    public String checkout(@PathVariable long id, Authentication auth, Model model, RedirectAttributes flash){
        Product product=products.findById(id).orElse(null);
        if(product==null||product.isSold()||!"AVAILABLE".equalsIgnoreCase(product.getListingStatus())||!"PUBLISHED".equalsIgnoreCase(product.getListingState())){flash.addFlashAttribute("notice","This listing is no longer available.");return "redirect:/";}
        if(product.getSellerEmail().equalsIgnoreCase(auth.getName())){flash.addFlashAttribute("notice","You cannot buy your own listing.");return "redirect:/products/"+id;}
        model.addAttribute("product",product);
        model.addAttribute("sellerName",users.findByEmailIgnoreCase(product.getSellerEmail()).map(u->u.getName()).orElse("Student seller"));
        model.addAttribute("gatewayEnabled",!sslStoreId.isBlank()&&!sslStorePassword.isBlank());
        return "checkout";
    }

    @PostMapping("/checkout/{id}")
    public String placeRequest(@PathVariable long id,@RequestParam String paymentMethod,
                               @RequestParam(required=false) String note,@RequestParam(defaultValue="false") boolean confirmOrder,
                               @RequestParam(defaultValue="")String phone,
                               @RequestParam(defaultValue="")String address,@RequestParam(defaultValue="")String city,
                               @RequestParam(defaultValue="")String postcode,Authentication auth,RedirectAttributes flash){
        Product product=products.findById(id).orElse(null);
        if(product==null||product.isSold()||!"AVAILABLE".equalsIgnoreCase(product.getListingStatus())){flash.addFlashAttribute("notice","This item is no longer available.");return "redirect:/";}
        String buyer=auth.getName();
        if(product.getSellerEmail().equalsIgnoreCase(buyer)){flash.addFlashAttribute("notice","You cannot buy your own listing.");return "redirect:/products/"+id;}
        String method=paymentMethod==null?"":paymentMethod.toUpperCase(Locale.ROOT);
        if(method.equals("PRACTICE"))return "redirect:/checkout/"+id+"/practice";
        if(method.equals("SSL_COMMERZ"))return beginSslCommerz(id,product,buyer,phone,address,city,postcode,flash);
        if(!method.equals("CASH_MEETUP")&&!method.equals("ONLINE_REQUEST")){flash.addFlashAttribute("notice","Choose a payment method.");return "redirect:/checkout/"+id;}
        if(!confirmOrder){flash.addFlashAttribute("notice","Please confirm the purchase request before continuing.");return "redirect:/checkout/"+id;}
        jdbc.update("insert into marketplace_orders(product_id,buyer_email,seller_email,amount,payment_method,status) values (?,?,?,?,?,?)",id,buyer,product.getSellerEmail(),product.getPrice(),method,"PENDING_SELLER");
        String buyerName=users.findByEmailIgnoreCase(buyer).map(u->u.getName()).orElse("A student");
        String payment=method.equals("CASH_MEETUP")?"cash at the meetup":"an online payment request";
        String message=buyerName+" wants to buy this item. Payment preference: "+payment+"."+(note==null||note.isBlank()?"":" Note: "+note.trim());
        jdbc.update("insert into chat_messages(product_id,sender_email,recipient_email,message,message_type) values (?,?,?,?,?)",id,buyer,product.getSellerEmail(),message,"PURCHASE_REQUEST");
        jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) values (?,?,?,?,?)",product.getSellerEmail(),"PURCHASE_REQUEST",id,product.getName(),buyerName+"  wants to buy your listing.");
        jdbc.update("insert into account_activity(email,event) values (?,?)",buyer,"Started checkout for listing #"+id);
        flash.addFlashAttribute("notice",method.equals("ONLINE_REQUEST")?"Purchase request confirmed. The seller has been notified. Payment is not processed by this app.":"Cash meetup request confirmed. The seller has been notified. Pay in person only after agreeing on a safe meetup.");
        return "redirect:/my-purchases";
    }

    @GetMapping("/checkout/{id}/practice")
    public String practiceCheckout(@PathVariable long id,Authentication auth,Model model,RedirectAttributes flash){
        Product product=products.findById(id).orElse(null);
        if(product==null||product.isSold()||!"AVAILABLE".equalsIgnoreCase(product.getListingStatus())||!"PUBLISHED".equalsIgnoreCase(product.getListingState())){flash.addFlashAttribute("notice","This listing is no longer available.");return "redirect:/";}
        if(product.getSellerEmail().equalsIgnoreCase(auth.getName())){flash.addFlashAttribute("notice","You cannot buy your own listing.");return "redirect:/products/"+id;}
        model.addAttribute("product",product);
        model.addAttribute("sellerName",users.findByEmailIgnoreCase(product.getSellerEmail()).map(u->u.getName()).orElse("Student seller"));
        return "practice-checkout";
    }

    @PostMapping("/checkout/{id}/practice")
    public String finishPracticeCheckout(@PathVariable long id,@RequestParam String result){
        if(!Set.of("success","cancel").contains(result))return "redirect:/checkout/"+id;
        return "redirect:/checkout/"+id+"/practice/result?result="+result;
    }

    @GetMapping("/checkout/{id}/practice/result")
    public String practiceResult(@PathVariable long id,@RequestParam(defaultValue="cancel")String result,Authentication auth,Model model,RedirectAttributes flash){
        Product product=products.findById(id).orElse(null);
        if(product==null){flash.addFlashAttribute("notice","This listing is no longer available.");return "redirect:/";}
        if(product.getSellerEmail().equalsIgnoreCase(auth.getName())){flash.addFlashAttribute("notice","You cannot buy your own listing.");return "redirect:/products/"+id;}
        model.addAttribute("product",product);
        model.addAttribute("completed", "success".equalsIgnoreCase(result));
        return "practice-result";
    }

    private String beginSslCommerz(long id,Product product,String buyer,String phone,String address,String city,String postcode,RedirectAttributes flash){
        if(sslStoreId.isBlank()||sslStorePassword.isBlank()){flash.addFlashAttribute("notice","Sandbox gateway is not configured yet. Choose another payment method.");return "redirect:/checkout/"+id;}
        if(phone.isBlank()||address.isBlank()||city.isBlank()||postcode.isBlank()){
            flash.addFlashAttribute("notice","Enter the phone, address, city and postcode requested by the gateway.");return "redirect:/checkout/"+id;
        }
        String tranId="SM"+UUID.randomUUID().toString().replace("-","").substring(0,24);
        int reserved=jdbc.update("update products set listing_status='RESERVED' where id=? and is_sold=false and listing_status='AVAILABLE' and listing_state='PUBLISHED'",id);
        if(reserved!=1){flash.addFlashAttribute("notice","This listing was just reserved or is no longer available.");return "redirect:/";}
        jdbc.update("insert into marketplace_orders(product_id,buyer_email,seller_email,amount,payment_method,status,provider_transaction_id) values (?,?,?,?,?,?,?)",
                id,buyer,product.getSellerEmail(),product.getPrice(),"SSLCOMMERZ","PAYMENT_PENDING",tranId);
        try{
            String name=users.findByEmailIgnoreCase(buyer).map(u->u.getName()).orElse("Student buyer");
            return "redirect:"+createSslSession(product,tranId,name,buyer,phone.trim(),address.trim(),city.trim(),postcode.trim());
        }catch(Exception ex){
            jdbc.update("update marketplace_orders set status='PAYMENT_FAILED' where provider_transaction_id=? and status='PAYMENT_PENDING'",tranId);
            jdbc.update("update products set listing_status='AVAILABLE' where id=? and listing_status='RESERVED'",id);
            flash.addFlashAttribute("notice","Could not start sandbox checkout. Check the sandbox credentials and try again.");return "redirect:/checkout/"+id;
        }
    }

    private String createSslSession(Product product,String tranId,String name,String email,String phone,String address,String city,String postcode)throws IOException,InterruptedException{
        Map<String,String> fields=new LinkedHashMap<>();
        fields.put("store_id",sslStoreId);fields.put("store_passwd",sslStorePassword);fields.put("total_amount",product.getPrice().setScale(2,RoundingMode.HALF_UP).toPlainString());
        fields.put("currency","BDT");fields.put("tran_id",tranId);fields.put("success_url",paymentBaseUrl+"/payments/sslcommerz/success");
        fields.put("fail_url",paymentBaseUrl+"/payments/sslcommerz/fail");fields.put("cancel_url",paymentBaseUrl+"/payments/sslcommerz/cancel");fields.put("ipn_url",paymentBaseUrl+"/payments/sslcommerz/ipn");
        fields.put("cus_name",name);fields.put("cus_email",email);fields.put("cus_phone",phone);fields.put("cus_add1",address);fields.put("cus_city",city);
        fields.put("cus_postcode",postcode);fields.put("cus_country","Bangladesh");fields.put("shipping_method","NO");fields.put("num_of_item","1");
        fields.put("product_name",product.getName().substring(0,Math.min(100,product.getName().length())));fields.put("product_category",product.getCategory());fields.put("product_profile","physical-goods");
        String body=fields.entrySet().stream().map(e->formEncode(e.getKey())+"="+formEncode(e.getValue())).reduce((a,b)->a+"&"+b).orElse("");
        HttpRequest request=HttpRequest.newBuilder(URI.create(SSL_SESSION_URL)).timeout(Duration.ofSeconds(30)).header("Content-Type","application/x-www-form-urlencoded; charset=UTF-8").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response=paymentHttp.send(request,HttpResponse.BodyHandlers.ofString());if(response.statusCode()!=200)throw new IllegalStateException("Provider unavailable");
        JsonNode result=json.readTree(response.body());String url=result.path("GatewayPageURL").asText();
        if(!"SUCCESS".equalsIgnoreCase(result.path("status").asText())||!url.startsWith("https://sandbox.sslcommerz.com/"))throw new IllegalStateException("Sandbox session rejected");
        return url;
    }

    @PostMapping("/payments/sslcommerz/success")
    public String sslSuccess(@RequestParam Map<String,String> payload){return "redirect:/my-purchases?payment="+(validateAndComplete(payload)?"success":"review");}

    @PostMapping("/payments/sslcommerz/ipn")
    @ResponseBody
    public ResponseEntity<String> sslIpn(@RequestParam Map<String,String> payload){return ResponseEntity.ok(validateAndComplete(payload)?"OK":"NOT_VALIDATED");}

    @PostMapping("/payments/sslcommerz/fail")
    public String sslFail(@RequestParam Map<String,String> payload){closePendingPayment(payload,"PAYMENT_FAILED");return "redirect:/my-purchases?payment=failed";}

    @PostMapping("/payments/sslcommerz/cancel")
    public String sslCancel(@RequestParam Map<String,String> payload){closePendingPayment(payload,"PAYMENT_CANCELLED");return "redirect:/my-purchases?payment=cancelled";}

    private void closePendingPayment(Map<String,String> payload,String status){
        String tranId=payload.getOrDefault("tran_id","").trim();if(tranId.isBlank())return;
        var rows=jdbc.queryForList("select product_id from marketplace_orders where provider_transaction_id=? and payment_method='SSLCOMMERZ' and status='PAYMENT_PENDING'",tranId);
        if(rows.isEmpty())return;
        jdbc.update("update marketplace_orders set status=? where provider_transaction_id=? and status='PAYMENT_PENDING'",status,tranId);
        long productId=((Number)rows.get(0).get("PRODUCT_ID")).longValue();
        Integer active=jdbc.queryForObject("select count(*) from marketplace_orders where product_id=? and status in ('PAYMENT_PENDING','PENDING_SELLER')",Integer.class,productId);
        if(active!=null&&active==0)jdbc.update("update products set listing_status='AVAILABLE' where id=? and listing_status='RESERVED' and is_sold=false",productId);
    }

    private boolean validateAndComplete(Map<String,String> payload){
        String tranId=payload.getOrDefault("tran_id","").trim(),valId=payload.getOrDefault("val_id","").trim();
        if(tranId.isBlank()||valId.isBlank()||sslStoreId.isBlank()||sslStorePassword.isBlank())return false;
        var found=jdbc.queryForList("select id,product_id,buyer_email,seller_email,amount,status from marketplace_orders where provider_transaction_id=? and payment_method='SSLCOMMERZ'",tranId);
        if(found.isEmpty())return false;
        Map<String,Object> order=found.get(0);
        try{
            String query="val_id="+formEncode(valId)+"&store_id="+formEncode(sslStoreId)+"&store_passwd="+formEncode(sslStorePassword)+"&format=json";
            HttpRequest request=HttpRequest.newBuilder(URI.create(SSL_VALIDATE_URL+"?"+query)).timeout(Duration.ofSeconds(30)).GET().build();
            HttpResponse<String> response=paymentHttp.send(request,HttpResponse.BodyHandlers.ofString());if(response.statusCode()!=200)return false;
            JsonNode v=json.readTree(response.body());
            if(!Set.of("VALID","VALIDATED").contains(v.path("status").asText().toUpperCase(Locale.ROOT))||!tranId.equals(v.path("tran_id").asText()))return false;
            String currency=v.path("currency_type").asText(v.path("currency").asText());
            if(!"BDT".equalsIgnoreCase(currency)||"1".equals(v.path("risk_level").asText()))return false;
            BigDecimal expected=new BigDecimal(String.valueOf(order.get("AMOUNT"))),received=new BigDecimal(v.path("amount").asText("0"));if(expected.compareTo(received)!=0)return false;
            long orderId=((Number)order.get("ID")).longValue(),productId=((Number)order.get("PRODUCT_ID")).longValue();
            int changed=jdbc.update("update marketplace_orders set status='PENDING_SELLER',paid_at=current_timestamp where id=? and status='PAYMENT_PENDING' and provider_transaction_id=?",orderId,tranId);
            if(changed==0)return "PENDING_SELLER".equalsIgnoreCase(String.valueOf(order.get("STATUS")));
            String buyer=String.valueOf(order.get("BUYER_EMAIL")),seller=String.valueOf(order.get("SELLER_EMAIL"));
            String buyerName=users.findByEmailIgnoreCase(buyer).map(u->u.getName()).orElse("A student"),title=products.findById(productId).map(Product::getName).orElse("the listing");
            jdbc.update("insert into chat_messages(product_id,sender_email,recipient_email,message,message_type) values (?,?,?,?,?)",productId,buyer,seller,buyerName+" completed a sandbox online payment for "+title+". Please coordinate a safe campus handover.","PURCHASE_REQUEST");
            jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) values (?,?,?,?,?)",seller,"PURCHASE_REQUEST",productId,title,"A buyer completed a sandbox online payment for your listing.");
            jdbc.update("insert into account_activity(email,event) values (?,?)",buyer,"Paid for listing #"+productId+" using SSLCommerz sandbox");return true;
        }catch(Exception ex){return false;}
    }

    private static String formEncode(String value){return URLEncoder.encode(value==null?"":value,StandardCharsets.UTF_8);}

    @Scheduled(fixedDelay=60000)
    public void expireAbandonedPayments(){
        Timestamp cutoff=Timestamp.from(Instant.now().minus(Duration.ofMinutes(30)));
        var ids=jdbc.queryForList("select distinct product_id from marketplace_orders where status='PAYMENT_PENDING' and created_at<?",Long.class,cutoff);
        jdbc.update("update marketplace_orders set status='PAYMENT_EXPIRED' where status='PAYMENT_PENDING' and created_at<?",cutoff);
        for(Long id:ids){Integer active=jdbc.queryForObject("select count(*) from marketplace_orders where product_id=? and status in ('PAYMENT_PENDING','PENDING_SELLER')",Integer.class,id);
            if(active!=null&&active==0)jdbc.update("update products set listing_status='AVAILABLE' where id=? and listing_status='RESERVED' and is_sold=false",id);}
    }

    @GetMapping("/my-purchases")
    public String purchases(Authentication auth,Model model,@RequestParam(required=false)String payment){
        model.addAttribute("orders",jdbc.queryForList("select o.id,o.product_id,o.amount,o.payment_method,o.status,o.created_at,p.name product_name,p.image_path from marketplace_orders o join products p on p.id=o.product_id where lower(o.buyer_email)=lower(?) order by o.id desc",auth.getName()));
        String paymentNotice=switch(payment==null?"":payment){case "success"->"Sandbox payment verified. Your purchase request was sent to the seller.";case "failed"->"The sandbox payment did not complete. You were not charged.";case "cancelled"->"You cancelled the sandbox payment. You were not charged.";case "review"->"We could not verify this payment yet. Contact support before trying again.";default->null;};
        model.addAttribute("paymentNotice",paymentNotice);
        return "my-purchases";
    }

    @GetMapping("/my-sales")
    public String sales(Authentication auth,Model model){
        model.addAttribute("orders",jdbc.queryForList("select o.id,o.product_id,o.buyer_email,b.id buyer_id,b.name buyer_name,o.amount,o.payment_method,o.status,o.created_at,p.name product_name,p.image_path from marketplace_orders o join products p on p.id=o.product_id join users b on lower(b.email)=lower(o.buyer_email) where lower(o.seller_email)=lower(?) and o.status<>'PAYMENT_PENDING' order by o.id desc",auth.getName()));
        return "my-sales";
    }

    @PostMapping("/my-sales/{orderId}/complete")
    @Transactional
    public String complete(@PathVariable long orderId,Authentication auth,RedirectAttributes flash){
        var rows=jdbc.queryForList("select o.product_id,o.buyer_email,o.seller_email,o.status,p.name from marketplace_orders o join products p on p.id=o.product_id where o.id=?",orderId);
        if(rows.isEmpty()||!auth.getName().equalsIgnoreCase(String.valueOf(rows.get(0).get("SELLER_EMAIL")))){flash.addFlashAttribute("notice","You are not allowed to update this order.");return "redirect:/my-sales";}
        var row=rows.get(0); if(!"PENDING_SELLER".equalsIgnoreCase(String.valueOf(row.get("STATUS")))){flash.addFlashAttribute("notice","This order has already been updated.");return "redirect:/my-sales";}
        long productId=((Number)row.get("PRODUCT_ID")).longValue();String buyer=String.valueOf(row.get("BUYER_EMAIL"));String productName=String.valueOf(row.get("NAME"));
        jdbc.update("update marketplace_orders set status='COMPLETED',paid_at=current_timestamp where id=?",orderId);
        jdbc.update("update products set is_sold=true,buyer_email=?,listing_status='SOLD',payment_method=(select payment_method from marketplace_orders where id=?),sold_at=current_timestamp where id=?",buyer,orderId,productId);
        jdbc.update("update marketplace_orders set status='CANCELLED' where product_id=? and id<>? and status='PENDING_SELLER'",productId,orderId);
        jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) values (?,?,?,?,?)",buyer,"ORDER_COMPLETED",productId,productName,"Seller marked your purchase as completed. You can now leave a review.");
        flash.addFlashAttribute("notice","Sale marked as complete. The listing is now shown as sold.");return "redirect:/my-sales";
    }

    @PostMapping("/my-sales/{orderId}/decline")
    public String decline(@PathVariable long orderId,Authentication auth,RedirectAttributes flash){
        int changed=jdbc.update("update marketplace_orders set status='DECLINED' where id=? and lower(seller_email)=lower(?) and status='PENDING_SELLER' and payment_method<>'SSLCOMMERZ'",orderId,auth.getName());
        if(changed>0)flash.addFlashAttribute("notice","Purchase request declined.");else flash.addFlashAttribute("notice","Could not update the request.");return "redirect:/my-sales";
    }
}
