package com.smartkrishi.controller;
import com.smartkrishi.entity.Advisory; import com.smartkrishi.entity.User; import com.smartkrishi.repository.AdvisoryRepository; import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*; import java.time.LocalDateTime; import java.util.List;
@RestController @RequestMapping("/api/farmer/advisories")
public class FarmerAdvisoryController{
 private final AdvisoryRepository advisories;private final AuthTokenService tokens;public FarmerAdvisoryController(AdvisoryRepository r,AuthTokenService t){advisories=r;tokens=t;}
 @GetMapping public List<Advisory> list(@RequestHeader("X-Auth-Token") String token){User farmer=tokens.requireUser(token);if(!"FARMER".equalsIgnoreCase(farmer.getRole()))throw new SecurityException("Farmer account required.");return advisories.findByActiveTrueOrderByCreatedAtDesc().stream().filter(a->a.getExpiresAt()==null||a.getExpiresAt().isAfter(LocalDateTime.now())).filter(a->blankOrSame(a.getState(),farmer.getState())&&blankOrSame(a.getDistrict(),farmer.getDistrict())).toList();}
 private boolean blankOrSame(String target,String local){return target==null||target.isBlank()||target.equalsIgnoreCase(local==null?"":local);}
}
