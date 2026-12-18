package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.FarmerRequest;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.FarmerRequestRepository;
import com.smartkrishi.repository.CropRecordRepository;
import com.smartkrishi.entity.CropRecord;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/farmer/requests")
public class FarmerRequestController {
    private final FarmerRequestRepository requests; private final AuthTokenService tokens; private final ActivityLogRepository logs; private final CropRecordRepository crops;
    public FarmerRequestController(FarmerRequestRepository requests,AuthTokenService tokens,ActivityLogRepository logs,CropRecordRepository crops){this.requests=requests;this.tokens=tokens;this.logs=logs;this.crops=crops;}
    @GetMapping public List<FarmerRequest> list(@RequestHeader("X-Auth-Token") String token){User farmer=tokens.requireUser(token);requireFarmer(farmer);return requests.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());}
    @PostMapping public FarmerRequest create(@RequestHeader("X-Auth-Token") String token,@RequestBody Map<String,String> body){
        User farmer=tokens.requireUser(token);requireFarmer(farmer);
        String title=clean(body.get("title")),details=clean(body.get("details")),category=clean(body.get("category"));
        if(title.isBlank()||details.isBlank()||category.isBlank())throw new IllegalArgumentException("Choose a category and enter a title and details.");
        FarmerRequest r=new FarmerRequest();r.setFarmer(farmer);r.setTitle(title.substring(0,Math.min(title.length(),160)));r.setDetails(details.substring(0,Math.min(details.length(),3000)));r.setCategory(category.substring(0,Math.min(category.length(),60)));
        String type=clean(body.get("requestType")).toUpperCase();r.setRequestType(Set.of("PAST_RECORD","PRESENT","FUTURE").contains(type)?type:"PRESENT");
        if("PAST_RECORD".equals(r.getRequestType())){
            try{Long cropId=Long.valueOf(clean(body.get("cropRecordId")));CropRecord crop=crops.findById(cropId).orElseThrow(()->new IllegalArgumentException("Choose a crop record for the correction."));if(!crop.getFarmer().getId().equals(farmer.getId()))throw new SecurityException("That crop record is not yours.");r.setCropRecordId(cropId);}catch(NumberFormatException e){throw new IllegalArgumentException("Choose a crop record for the correction.");}
            String field=clean(body.get("proposedField"));String proposed=clean(body.get("proposedValue"));if(field.isBlank()||proposed.isBlank())throw new IllegalArgumentException("Choose the record field and enter the requested value.");r.setProposedField(field.substring(0,Math.min(field.length(),40)));r.setProposedValue(proposed.substring(0,Math.min(proposed.length(),500)));
        }
        String priority=clean(body.get("priority")).toUpperCase();r.setPriority(Set.of("NORMAL","URGENT","CRITICAL").contains(priority)?priority:"NORMAL");r.setStatus("PENDING_REVIEW");
        FarmerRequest saved=requests.save(r);logs.save(new ActivityLog(farmer.getFullName(),"FARMER","FARMER_REQUEST","Submitted " + saved.getRequestType().toLowerCase() + " request #" + saved.getId()));return saved;
    }
    @DeleteMapping("/{id}") public Map<String,String> cancel(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id){User farmer=tokens.requireUser(token);FarmerRequest r=requests.findById(id).orElseThrow(()->new IllegalArgumentException("Request not found."));if(!r.getFarmer().getId().equals(farmer.getId()))throw new SecurityException("Not your request.");if(!"PENDING_REVIEW".equals(r.getStatus()))throw new IllegalArgumentException("Only pending requests can be withdrawn.");r.setStatus("WITHDRAWN");r.setReviewedAt(LocalDateTime.now());requests.save(r);return Map.of("message","Request withdrawn.");}
    private void requireFarmer(User u){if(!"FARMER".equalsIgnoreCase(u.getRole()))throw new SecurityException("Farmer account required.");}
    private String clean(String s){return s==null?"":s.trim();}
}
