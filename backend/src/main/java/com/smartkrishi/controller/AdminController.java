package com.smartkrishi.controller;

import com.smartkrishi.entity.*;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final FarmRepository farmRepository;
    private final CropRecordRepository cropRecordRepository;
    private final CropMasterRepository cropMasterRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final CropSaleRepository cropSaleRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final FarmerRequestRepository farmerRequestRepository;
    private final AdvisoryRepository advisoryRepository;
    private final MandiPriceRepository mandiPriceRepository;

    public AdminController(UserRepository userRepository,
                           FarmRepository farmRepository,
                           CropRecordRepository cropRecordRepository,
                           CropMasterRepository cropMasterRepository,
                           ExpenseCategoryRepository categoryRepository,
                           ExpenseRepository expenseRepository,
                           CropSaleRepository cropSaleRepository,
                           ActivityLogRepository activityLogRepository,
                           AuthTokenService authTokenService,
                           BCryptPasswordEncoder passwordEncoder,
                           FarmerRequestRepository farmerRequestRepository,
                           AdvisoryRepository advisoryRepository,
                           MandiPriceRepository mandiPriceRepository) {
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
        this.cropRecordRepository = cropRecordRepository;
        this.cropMasterRepository = cropMasterRepository;
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.cropSaleRepository = cropSaleRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
        this.passwordEncoder = passwordEncoder;
        this.farmerRequestRepository = farmerRequestRepository;
        this.advisoryRepository = advisoryRepository;
        this.mandiPriceRepository = mandiPriceRepository;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getAdminDashboard(@RequestHeader("X-Auth-Token") String token) {
        User viewer=authTokenService.requireAdmin(token);
        BigDecimal totalExpenses = expenseRepository.sumAllExpenses();
        BigDecimal totalSales = cropSaleRepository.sumAllSales();
        boolean superAdmin="ADMIN".equalsIgnoreCase(viewer.getRole());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalFarmers", superAdmin?userRepository.countNonDeletedByRole("FARMER"):scopeUsers(viewer,userRepository.findNonDeletedByRole("FARMER")).size());
        res.put("deletedFarmers", superAdmin?userRepository.countDeletedByRole("FARMER"):scopeUsers(viewer,userRepository.findDeletedByRole("FARMER")).size());
        res.put("totalFarms", superAdmin?farmRepository.count():farmRepository.findAll().stream().filter(f->inScope(viewer,f.getFarmer())).count());
        res.put("totalCrops", superAdmin?cropRecordRepository.count():cropRecordRepository.findAll().stream().filter(c->inScope(viewer,c.getFarmer())).count());
        res.put("totalExpenseCategories", categoryRepository.count());
        res.put("totalCatalogCrops", cropMasterRepository.count());
        res.put("totalSystemExpenses", superAdmin?totalExpenses:BigDecimal.ZERO);
        res.put("totalSystemSales", superAdmin?totalSales:BigDecimal.ZERO);
        res.put("netSystemProfit", superAdmin?totalSales.subtract(totalExpenses):BigDecimal.ZERO);
        res.put("pendingRequests", superAdmin?farmerRequestRepository.countByStatus("PENDING_REVIEW"):farmerRequestRepository.findAllByOrderByCreatedAtDesc().stream().filter(r->inScope(viewer,r.getFarmer())&&"PENDING_REVIEW".equals(r.getStatus())).count());
        res.put("activeAdvisories", superAdmin?advisoryRepository.countByActiveTrue():advisoryRepository.findByActiveTrueOrderByCreatedAtDesc().stream().filter(a->(a.getState()==null||a.getState().isBlank()||a.getState().equalsIgnoreCase(viewer.getState()))&&(a.getDistrict()==null||a.getDistrict().isBlank()||a.getDistrict().equalsIgnoreCase(viewer.getDistrict()))).count());
        res.put("recentActivities", superAdmin?activityLogRepository.findTop50ByOrderByCreatedAtDesc():List.of());
        return res;
    }

    @GetMapping("/farmers")
    public List<User> getAllFarmers(@RequestHeader("X-Auth-Token") String token) {
        User staff=authTokenService.requireAdmin(token);
        return scopeUsers(staff,userRepository.findNonDeletedByRole("FARMER"));
    }

    @PatchMapping("/farmers/{id}/kyc-status")
    public User setKycStatus(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id,@RequestBody Map<String,String> body){
        User staff=authTokenService.requireAdmin(token);User farmer=userRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Farmer not found."));requireInScope(staff,farmer);
        if(!"FARMER".equalsIgnoreCase(farmer.getRole()))throw new IllegalArgumentException("Only farmer KYC can be updated.");
        String status=String.valueOf(body.getOrDefault("status","PENDING")).toUpperCase(Locale.ROOT);
        if(!Set.of("PENDING","IN_REVIEW","VERIFIED","REJECTED").contains(status))throw new IllegalArgumentException("Choose a valid KYC status.");
        farmer.setKycStatus(status);User saved=userRepository.save(farmer);activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"KYC_STATUS",status+" KYC for "+farmer.getFullName()));return saved;
    }

    @GetMapping("/records")
    public List<Map<String,Object>> getRecords(@RequestHeader("X-Auth-Token") String token){
        User staff=authTokenService.requireAdmin(token);
        return cropRecordRepository.findAll().stream().filter(c->inScope(staff,c.getFarmer())).map(c->{Map<String,Object> row=new LinkedHashMap<>();row.put("id",c.getId());row.put("cropName",c.getCropName());row.put("variety",c.getVariety());row.put("season",c.getSeason());row.put("sowingDate",c.getSowingDate());row.put("status",c.getStatus());row.put("historicalEntry",c.getHistoricalEntry());row.put("areaAcres",c.getCultivatedAreaAcres());row.put("farmerName",c.getFarmer().getFullName());row.put("farmerId",c.getFarmer().getId());row.put("district",c.getFarmer().getDistrict());row.put("state",c.getFarmer().getState());row.put("farmName",c.getFarm().getFarmName());return row;}).toList();
    }

    @GetMapping("/requests")
    public List<FarmerRequest> getFarmerRequests(@RequestHeader("X-Auth-Token") String token){User staff=authTokenService.requireAdmin(token);return farmerRequestRepository.findAllByOrderByCreatedAtDesc().stream().filter(r->inScope(staff,r.getFarmer())).toList();}

    @PatchMapping("/requests/{id}")
    @Transactional
    public FarmerRequest reviewFarmerRequest(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id,@RequestBody Map<String,String> body){
        User staff=authTokenService.requireAdmin(token);FarmerRequest r=farmerRequestRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Farmer request not found."));requireInScope(staff,r.getFarmer());
        String status=String.valueOf(body.getOrDefault("status","")).toUpperCase(Locale.ROOT);
        if(!Set.of("IN_PROGRESS","APPROVED","REJECTED","RESOLVED").contains(status))throw new IllegalArgumentException("Choose an allowed review status.");
        if("APPROVED".equals(status)&&"PAST_RECORD".equals(r.getRequestType())){
            CropRecord crop=cropRecordRepository.findById(r.getCropRecordId()).orElseThrow(()->new IllegalArgumentException("Linked crop record no longer exists."));
            String field=r.getProposedField(),next=r.getProposedValue(),before;
            switch(field){
                case "cropName" -> {before=crop.getCropName();crop.setCropName(next);}
                case "variety" -> {before=crop.getVariety();crop.setVariety(next);}
                case "season" -> {before=crop.getSeason();if(!Set.of("KHARIF","RABI","ZAID").contains(next.toUpperCase(Locale.ROOT)))throw new IllegalArgumentException("Season correction must be Kharif, Rabi, or Zaid.");crop.setSeason(next);}
                case "sowingDate" -> {before=String.valueOf(crop.getSowingDate());crop.setSowingDate(LocalDate.parse(next));crop.setHistoricalEntry(crop.getSowingDate().isBefore(LocalDate.now()));}
                case "expectedHarvestDate" -> {before=String.valueOf(crop.getExpectedHarvestDate());crop.setExpectedHarvestDate(LocalDate.parse(next));}
                case "cultivatedAreaAcres" -> {before=String.valueOf(crop.getCultivatedAreaAcres());crop.setCultivatedAreaAcres(new BigDecimal(next));}
                case "status" -> {before=crop.getStatus();String normalized=next.toUpperCase(Locale.ROOT);if(!Set.of("PLANNED","SOWN_ACTIVE","GROWING","HARVESTED","SOLD_SETTLED","ARCHIVED").contains(normalized))throw new IllegalArgumentException("Invalid lifecycle status correction.");crop.setStatus(normalized);if("ARCHIVED".equals(normalized))crop.setLockedAt(LocalDateTime.now());}
                case "growthStage" -> {before=crop.getGrowthStage();crop.setGrowthStage(next);}
                case "notes" -> {before=crop.getNotes();crop.setNotes(next);}
                default -> throw new IllegalArgumentException("This record field cannot be corrected through a request.");
            }
            cropRecordRepository.save(crop);
            activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"PAST_RECORD_CORRECTION","Approved crop record #"+crop.getId()+" field "+field+": '"+before+"' → '"+next+"'. Farmer reason: "+r.getDetails()));
        }
        r.setStatus(status);r.setResponse(String.valueOf(body.getOrDefault("response","")).trim());r.setReviewer(staff);r.setReviewedAt(LocalDateTime.now());FarmerRequest saved=farmerRequestRepository.save(r);
        activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"REVIEW_REQUEST",status+" farmer request #"+id));return saved;
    }

    @GetMapping("/roles")
    public List<Map<String,Object>> getStaff(@RequestHeader("X-Auth-Token") String token){authTokenService.requireSuperAdmin(token);return userRepository.findAll().stream().filter(u->Set.of("ADMIN","DISTRICT_OFFICER","AGRONOMIST","FIELD_OFFICER").contains(u.getRole().toUpperCase(Locale.ROOT))).map(u->{Map<String,Object> row=new LinkedHashMap<>();row.put("id",u.getId());row.put("fullName",u.getFullName());row.put("email",u.getEmail());row.put("phone",u.getPhone());row.put("employeeId",u.getEmployeeId());row.put("district",u.getDistrict());row.put("state",u.getState());row.put("role",u.getRole());row.put("active",u.getActive());return row;}).toList();}

    @PostMapping("/roles")
    public Map<String,Object> createStaff(@RequestHeader("X-Auth-Token") String token,@RequestBody Map<String,String> body){
        User admin=authTokenService.requireAdmin(token);if(!"ADMIN".equalsIgnoreCase(admin.getRole()))throw new SecurityException("Only a Super Admin can provision staff accounts.");
        String name=required(body,"fullName",100),email=required(body,"email",120).toLowerCase(Locale.ROOT),phone=normalizeStaffPhone(required(body,"phone",20)),employeeId=required(body,"employeeId",40),role=required(body,"role",32).toUpperCase(Locale.ROOT),password=required(body,"password",120),assignedDistrict=required(body,"district",100),assignedState=required(body,"state",100);
        if(!Set.of("DISTRICT_OFFICER","AGRONOMIST","FIELD_OFFICER").contains(role))throw new IllegalArgumentException("Choose a district officer, agronomist, or field officer role.");
        if(password.length()<12)throw new IllegalArgumentException("Employee passwords must be at least 12 characters.");
        if(userRepository.existsByEmailIgnoreCase(email)||userRepository.existsByEmployeeIdIgnoreCase(employeeId)||userRepository.existsByPhone(phone))throw new IllegalArgumentException("Email, employee ID, or phone number is already assigned.");
        User staff=new User();staff.setFullName(name);staff.setEmail(email);staff.setPhone(phone);staff.setEmployeeId(employeeId);staff.setRole(role);staff.setPasswordHash(passwordEncoder.encode(password));staff.setActive(true);staff.setDeleted(false);staff.setKycStatus("PENDING");staff.setState(assignedState);staff.setDistrict(assignedDistrict);User saved=userRepository.save(staff);
        activityLogRepository.save(new ActivityLog(admin.getFullName(),admin.getRole(),"CREATE_STAFF", "Created "+role+" account for "+saved.getEmployeeId()));
        Map<String,Object> out=new LinkedHashMap<>();out.put("id",saved.getId());out.put("fullName",saved.getFullName());out.put("email",saved.getEmail());out.put("employeeId",saved.getEmployeeId());out.put("role",saved.getRole());out.put("active",saved.getActive());return out;
    }

    @PatchMapping("/roles/{id}/toggle")
    public Map<String,Object> toggleStaff(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id){
        User admin=authTokenService.requireAdmin(token);if(!"ADMIN".equalsIgnoreCase(admin.getRole()))throw new SecurityException("Only a Super Admin can change staff access.");User staff=userRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Staff account not found."));
        if(!Set.of("DISTRICT_OFFICER","AGRONOMIST","FIELD_OFFICER").contains(staff.getRole().toUpperCase(Locale.ROOT)))throw new IllegalArgumentException("The bootstrap administrator cannot be disabled here.");
        staff.setActive(!Boolean.TRUE.equals(staff.getActive()));User saved=userRepository.save(staff);if(!Boolean.TRUE.equals(saved.getActive()))authTokenService.invalidateUserTokens(saved.getId());activityLogRepository.save(new ActivityLog(admin.getFullName(),admin.getRole(),"STAFF_ACCESS",(saved.getActive()?"Activated ":"Deactivated ")+saved.getEmployeeId()));return Map.of("id",saved.getId(),"active",saved.getActive());
    }

    private String normalizeStaffPhone(String phone){String p=phone.replaceAll("[\\s()\\-]","");if(p.matches("\\d{10}"))p="+91"+p;if(!p.matches("\\+[1-9]\\d{7,14}"))throw new IllegalArgumentException("Use a mobile number in international format, such as +919876543210.");return p;}
    private List<User> scopeUsers(User staff,List<User> farmers){return farmers.stream().filter(f->inScope(staff,f)).toList();}
    private boolean inScope(User staff,User farmer){String role=staff.getRole().toUpperCase(Locale.ROOT);if("ADMIN".equals(role))return true;if(!Set.of("DISTRICT_OFFICER","AGRONOMIST","FIELD_OFFICER").contains(role))return false;String district=trim(staff.getDistrict(),100),state=trim(staff.getState(),100);return !district.isBlank()&&!state.isBlank()&&district.equalsIgnoreCase(trim(farmer.getDistrict(),100))&&state.equalsIgnoreCase(trim(farmer.getState(),100));}
    private void requireInScope(User staff,User farmer){if(!inScope(staff,farmer))throw new SecurityException("This farmer is outside your assigned district.");}

    @GetMapping("/advisories")
    public List<Advisory> getAdvisories(@RequestHeader("X-Auth-Token") String token){User staff=authTokenService.requireAdmin(token);if("ADMIN".equalsIgnoreCase(staff.getRole()))return advisoryRepository.findAllByOrderByCreatedAtDesc();return advisoryRepository.findAllByOrderByCreatedAtDesc().stream().filter(a->(a.getDistrict()==null||a.getDistrict().isBlank()||a.getDistrict().equalsIgnoreCase(staff.getDistrict()))&&(a.getState()==null||a.getState().isBlank()||a.getState().equalsIgnoreCase(staff.getState()))).toList();}

    @PostMapping("/advisories")
    public Advisory createAdvisory(@RequestHeader("X-Auth-Token") String token,@RequestBody Map<String,String> body){
        User staff=authTokenService.requireAdmin(token);Advisory a=new Advisory();a.setCreatedBy(staff);
        a.setCategory(required(body,"category",40));a.setTitle(required(body,"title",160));a.setMessage(required(body,"message",3000));
        a.setState(trim(body.get("state"),100));a.setDistrict(trim(body.get("district"),100));a.setCrop(trim(body.get("crop"),100));a.setLanguage(trim(body.get("language"),20));if(!"ADMIN".equalsIgnoreCase(staff.getRole())){if(!trim(staff.getState(),100).isBlank()&&!a.getState().isBlank()&&!a.getState().equalsIgnoreCase(staff.getState()))throw new SecurityException("You cannot publish outside your assigned state.");if(!trim(staff.getDistrict(),100).isBlank()&&!a.getDistrict().isBlank()&&!a.getDistrict().equalsIgnoreCase(staff.getDistrict()))throw new SecurityException("You cannot publish outside your assigned district.");a.setState(staff.getState());a.setDistrict(staff.getDistrict());}
        String expiry=trim(body.get("expiresAt"),40);if(!expiry.isBlank())try{a.setExpiresAt(LocalDateTime.parse(expiry));}catch(Exception e){throw new IllegalArgumentException("Expiry must use a valid local date and time.");}
        Advisory saved=advisoryRepository.save(a);activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"ADVISORY_CREATED","Published advisory #"+saved.getId()+": "+saved.getTitle()));return saved;
    }

    @PatchMapping("/advisories/{id}/toggle")
    public Advisory toggleAdvisory(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id){User staff=authTokenService.requireAdmin(token);Advisory a=advisoryRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Advisory not found."));if(!"ADMIN".equalsIgnoreCase(staff.getRole())&&(!Objects.equals(trim(a.getDistrict(),100).toLowerCase(Locale.ROOT),trim(staff.getDistrict(),100).toLowerCase(Locale.ROOT))||!Objects.equals(trim(a.getState(),100).toLowerCase(Locale.ROOT),trim(staff.getState(),100).toLowerCase(Locale.ROOT))))throw new SecurityException("This advisory is outside your district scope.");a.setActive(!Boolean.TRUE.equals(a.getActive()));Advisory saved=advisoryRepository.save(a);activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"ADVISORY_STATUS","Set advisory #"+id+" active="+saved.getActive()));return saved;}

    private String required(Map<String,String> body,String key,int max){String v=trim(body.get(key),max);if(v.isBlank())throw new IllegalArgumentException("Enter the "+key+".");return v;}
    private String trim(String value,int max){String v=value==null?"":value.trim();return v.substring(0,Math.min(v.length(),max));}

    @GetMapping("/mandi-prices")
    public List<MandiPrice> listMandiPrices(@RequestHeader("X-Auth-Token") String token){User staff=authTokenService.requireAdmin(token);return mandiPriceRepository.findTop200ByOrderByPriceDateDescCreatedAtDesc().stream().filter(p->"ADMIN".equalsIgnoreCase(staff.getRole())||(p.getState().equalsIgnoreCase(staff.getState())&&p.getDistrict().equalsIgnoreCase(staff.getDistrict()))).toList();}

    @PostMapping("/mandi-prices")
    public MandiPrice createMandiPrice(@RequestHeader("X-Auth-Token") String token,@RequestBody Map<String,String> body){
        User staff=authTokenService.requireAdmin(token);MandiPrice p=new MandiPrice();p.setVerifiedBy(staff);
        String state=required(body,"state",100),district=required(body,"district",100);if(!"ADMIN".equalsIgnoreCase(staff.getRole())&&(!state.equalsIgnoreCase(staff.getState())||!district.equalsIgnoreCase(staff.getDistrict())))throw new SecurityException("Only a Super Admin can enter prices outside the assigned district.");
        p.setState(state);p.setDistrict(district);p.setMarket(required(body,"market",100));p.setCommodity(required(body,"commodity",100));p.setVariety(trim(body.get("variety"),100));String priceType=trim(body.get("priceType"),20).toUpperCase(Locale.ROOT);if(!Set.of("MANDI","MSP").contains(priceType))throw new IllegalArgumentException("Choose Mandi observation or MSP reference.");p.setPriceType(priceType);p.setSourceName(required(body,"sourceName",120));p.setSourceUrl(trim(body.get("sourceUrl"),600));
        p.setUnit(trim(body.get("unit"),20).isBlank()?"INR/quintal":trim(body.get("unit"),20));
        try{p.setMinPrice(new BigDecimal(required(body,"minPrice",30)));p.setModalPrice(new BigDecimal(required(body,"modalPrice",30)));p.setMaxPrice(new BigDecimal(required(body,"maxPrice",30)));p.setPriceDate(LocalDate.parse(required(body,"priceDate",20)));}catch(NumberFormatException|java.time.format.DateTimeParseException ex){throw new IllegalArgumentException("Enter valid price numbers and a date.");}
        if(p.getMinPrice().signum()<0||p.getMinPrice().compareTo(p.getModalPrice())>0||p.getModalPrice().compareTo(p.getMaxPrice())>0)throw new IllegalArgumentException("Prices must be non-negative and ordered: minimum ≤ modal ≤ maximum.");
        if(p.getPriceDate().isAfter(LocalDate.now()))throw new IllegalArgumentException("A mandi observation date cannot be in the future.");
        MandiPrice saved=mandiPriceRepository.save(p);activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"MANDI_PRICE_ADDED","Added staff-verified "+saved.getCommodity()+" rate for "+saved.getMarket()+" on "+saved.getPriceDate()+" from "+saved.getSourceName()));return saved;
    }

    @PatchMapping("/mandi-prices/{id}/toggle")
    public MandiPrice toggleMandiPrice(@RequestHeader("X-Auth-Token") String token,@PathVariable Long id){User staff=authTokenService.requireAdmin(token);MandiPrice p=mandiPriceRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Price record not found."));if(!"ADMIN".equalsIgnoreCase(staff.getRole())&&(!p.getState().equalsIgnoreCase(staff.getState())||!p.getDistrict().equalsIgnoreCase(staff.getDistrict())))throw new SecurityException("This price record is outside your district scope.");p.setActive(!p.getActive());MandiPrice saved=mandiPriceRepository.save(p);activityLogRepository.save(new ActivityLog(staff.getFullName(),staff.getRole(),"MANDI_PRICE_STATUS","Set verified price #"+id+" active="+saved.getActive()));return saved;}

    @GetMapping("/farmers/deleted")
    public List<User> getDeletedFarmers(@RequestHeader("X-Auth-Token") String token) {
        User staff=authTokenService.requireAdmin(token);
        return scopeUsers(staff,userRepository.findDeletedByRole("FARMER"));
    }

    @PutMapping("/farmers/{id}")
    public User updateFarmer(@RequestHeader("X-Auth-Token") String token,
                             @PathVariable Long id,
                             @RequestBody Map<String, Object> req) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer account not found."));
        if (!"FARMER".equalsIgnoreCase(farmer.getRole())) {
            throw new IllegalArgumentException("Only farmer accounts can be edited here.");
        }
        requireInScope(admin,farmer);

        String fullName = String.valueOf(req.getOrDefault("fullName", farmer.getFullName())).trim();
        String email = String.valueOf(req.getOrDefault("email", farmer.getEmail())).trim();
        String phone = String.valueOf(req.getOrDefault("phone", farmer.getPhone())).trim();

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException("Name, Gmail ID, and Phone number are required.");
        }
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new IllegalArgumentException("Another user already has this Gmail ID.");
        }

        farmer.setFullName(fullName);
        farmer.setEmail(email);
        farmer.setPhone(phone);
        if (req.containsKey("village")) {
            farmer.setVillage(String.valueOf(req.getOrDefault("village", "")).trim());
        }
        if (req.containsKey("district")) {
            farmer.setDistrict(String.valueOf(req.getOrDefault("district", "")).trim());
        }
        if (req.containsKey("state")) {
            farmer.setState(String.valueOf(req.getOrDefault("state", "")).trim());
        }
        if(req.containsKey("kycStatus")){
            String kyc=String.valueOf(req.get("kycStatus")).trim().toUpperCase(Locale.ROOT);
            if(!Set.of("PENDING","IN_REVIEW","VERIFIED","REJECTED").contains(kyc))throw new IllegalArgumentException("Choose a valid KYC status.");
            farmer.setKycStatus(kyc);
        }

        boolean passwordUpdated = false;
        if (req.get("password") != null) {
            String newPassword = String.valueOf(req.get("password")).trim();
            if (!newPassword.isEmpty()) {
                if (newPassword.length() < 12) {
                    throw new IllegalArgumentException("New password must be at least 12 characters.");
                }
                farmer.setPasswordHash(passwordEncoder.encode(newPassword));
                passwordUpdated = true;
            }
        }

        User saved = userRepository.save(farmer);
        if (passwordUpdated) authTokenService.invalidateUserTokens(saved.getId());
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "EDIT_FARMER",
                "Updated farmer details for " + saved.getFullName() + " (" + saved.getEmail() + ")"
                        + (passwordUpdated ? " including password reset" : "")));
        return saved;
    }

    @PatchMapping("/farmers/{id}/toggle-status")
    public User toggleFarmerStatus(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        requireInScope(admin,farmer);
        if (Boolean.TRUE.equals(farmer.getDeleted())) {
            throw new IllegalArgumentException("Account is temporarily deleted. Restore it first.");
        }
        farmer.setActive(!Boolean.TRUE.equals(farmer.getActive()));
        User saved = userRepository.save(farmer);
        if (!Boolean.TRUE.equals(saved.getActive())) {
            authTokenService.invalidateUserTokens(saved.getId());
        }
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "USER_STATUS",
                (saved.getActive() ? "Activated" : "Deactivated") + " farmer account: " + saved.getFullName()));
        return saved;
    }

    @PatchMapping("/farmers/{id}/soft-delete")
    public User softDeleteFarmer(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        if (!"FARMER".equalsIgnoreCase(farmer.getRole())) {
            throw new IllegalArgumentException("Cannot delete admin account.");
        }
        requireInScope(admin,farmer);
        farmer.setDeleted(true);
        farmer.setActive(false);
        farmer.setDeletedAt(LocalDateTime.now());
        User saved = userRepository.save(farmer);
        authTokenService.invalidateUserTokens(saved.getId());
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "TEMP_DELETE_FARMER",
                "Temporarily deleted farmer account: " + saved.getFullName() + " (" + saved.getEmail() + ")"));
        return saved;
    }

    @PatchMapping("/farmers/{id}/restore")
    public User restoreFarmer(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        requireInScope(admin,farmer);
        farmer.setDeleted(false);
        farmer.setActive(true);
        farmer.setDeletedAt(null);
        User saved = userRepository.save(farmer);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "RESTORE_FARMER",
                "Restored farmer account: " + saved.getFullName() + " (" + saved.getEmail() + ")"));
        return saved;
    }

    @GetMapping("/categories")
    public List<ExpenseCategory> getAllCategories(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return categoryRepository.findAll();
    }

    @PostMapping("/categories")
    public ExpenseCategory createCategory(@RequestHeader("X-Auth-Token") String token,
                                          @RequestBody ExpenseCategory req) {
        User admin = authTokenService.requireAdmin(token);
        if (categoryRepository.existsByNameIgnoreCase(req.getName().trim())) {
            throw new IllegalArgumentException("Category already exists.");
        }
        req.setName(req.getName().trim());
        req.setActive(true);
        ExpenseCategory saved = categoryRepository.save(req);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "ADD_CATEGORY",
                "Created expense category: " + saved.getName()));
        return saved;
    }

    @PatchMapping("/categories/{id}/toggle")
    public ExpenseCategory toggleCategory(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        ExpenseCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found."));
        cat.setActive(!Boolean.TRUE.equals(cat.getActive()));
        return categoryRepository.save(cat);
    }

    @GetMapping("/crop-catalog")
    public List<CropMaster> getAllCatalogCrops(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return cropMasterRepository.findAll();
    }

    @PostMapping("/crop-catalog")
    public CropMaster createCatalogCrop(@RequestHeader("X-Auth-Token") String token,
                                        @RequestBody CropMaster req) {
        User admin = authTokenService.requireAdmin(token);
        if (cropMasterRepository.existsByCropNameIgnoreCase(req.getCropName().trim())) {
            throw new IllegalArgumentException("Crop already exists in catalog.");
        }
        req.setCropName(req.getCropName().trim());
        req.setActive(true);
        CropMaster saved = cropMasterRepository.save(req);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "ADD_CATALOG_CROP",
                "Added crop to catalog: " + saved.getCropName()));
        return saved;
    }

    @PatchMapping("/crop-catalog/{id}/toggle")
    public CropMaster toggleCatalogCrop(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        CropMaster crop = cropMasterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Crop not found in catalog."));
        crop.setActive(!Boolean.TRUE.equals(crop.getActive()));
        return cropMasterRepository.save(crop);
    }

    @DeleteMapping("/crop-catalog/{id}")
    public Map<String, String> deleteCatalogCrop(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        cropMasterRepository.deleteById(id);
        return Map.of("message", "Crop removed from catalog");
    }

    @GetMapping("/activities")
    public List<ActivityLog> getActivities(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireSuperAdmin(token);
        return activityLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
