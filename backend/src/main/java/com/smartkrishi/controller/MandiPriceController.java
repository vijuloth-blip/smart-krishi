package com.smartkrishi.controller;
import com.smartkrishi.entity.MandiPrice; import com.smartkrishi.entity.User; import com.smartkrishi.repository.MandiPriceRepository; import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/farmer/market")
public class MandiPriceController{
 private final MandiPriceRepository prices;private final AuthTokenService tokens;public MandiPriceController(MandiPriceRepository p,AuthTokenService t){prices=p;tokens=t;}
 @GetMapping("/verified-prices") public List<Map<String,Object>> list(@RequestHeader("X-Auth-Token") String token,@RequestParam(required=false) String state,@RequestParam(required=false) String district,@RequestParam(required=false) String commodity){User farmer=tokens.requireUser(token);if(!"FARMER".equalsIgnoreCase(farmer.getRole()))throw new SecurityException("Farmer account required.");String s=clean(state),d=clean(district),c=clean(commodity);return prices.findTop200ByActiveTrueOrderByPriceDateDescCreatedAtDesc().stream().filter(p->s.isBlank()||p.getState().equalsIgnoreCase(s)).filter(p->d.isBlank()||p.getDistrict().equalsIgnoreCase(d)).filter(p->c.isBlank()||p.getCommodity().toLowerCase(Locale.ROOT).contains(c.toLowerCase(Locale.ROOT))).map(this::asMap).toList();}
 private Map<String,Object> asMap(MandiPrice p){Map<String,Object> m=new LinkedHashMap<>();m.put("id",p.getId());m.put("state",p.getState());m.put("district",p.getDistrict());m.put("market",p.getMarket());m.put("commodity",p.getCommodity());m.put("variety",p.getVariety());m.put("priceType",p.getPriceType());m.put("minPrice",p.getMinPrice());m.put("modalPrice",p.getModalPrice());m.put("maxPrice",p.getMaxPrice());m.put("unit",p.getUnit());m.put("sourceName",p.getSourceName());m.put("sourceUrl",p.getSourceUrl());m.put("priceDate",p.getPriceDate());return m;}
 private String clean(String v){return v==null?"":v.trim();}
}
