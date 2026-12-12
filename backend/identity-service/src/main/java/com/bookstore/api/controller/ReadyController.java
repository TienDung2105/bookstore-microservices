package com.bookstore.api.controller;
import com.bookstore.api.common.ServiceHttp;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
public class ReadyController {
 private final ServiceHttp http;
 public ReadyController(ServiceHttp http){this.http=http;}
 @GetMapping("/ready") public Map<String,Object> ready(){
  var states=new LinkedHashMap<String,String>();states.put("identity","ok");
  for(var name:List.of("catalog","cart","order","inventory","promotion","review")){
   http.get(name,"/api/v1/health",Map.class);states.put(name,"ok");
  }
  return Map.of("status","ok","services",states);
 }
}
