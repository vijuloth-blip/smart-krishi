package com.smartkrishi.config;

import com.smartkrishi.entity.CropMaster;
import com.smartkrishi.entity.ExpenseCategory;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.CropMasterRepository;
import com.smartkrishi.repository.ExpenseCategoryRepository;
import com.smartkrishi.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {
    private final ExpenseCategoryRepository categoryRepository;
    private final CropMasterRepository cropMasterRepository;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;
    private final String adminPhone;
    private final String adminEmployeeId;

    public DataSeeder(ExpenseCategoryRepository categoryRepository,
                      CropMasterRepository cropMasterRepository,
                      UserRepository userRepository,
                      ActivityLogRepository activityLogRepository,
                      BCryptPasswordEncoder passwordEncoder,
                      @Value("${SMARTKRISHI_ADMIN_EMAIL:}") String adminEmail,
                      @Value("${SMARTKRISHI_ADMIN_PASSWORD:}") String adminPassword,
                      @Value("${SMARTKRISHI_ADMIN_NAME:Platform Administrator}") String adminName,
                      @Value("${SMARTKRISHI_ADMIN_PHONE:}") String adminPhone,
                      @Value("${SMARTKRISHI_ADMIN_EMPLOYEE_ID:}") String adminEmployeeId) {
        this.categoryRepository = categoryRepository;
        this.cropMasterRepository = cropMasterRepository;
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminName = adminName;
        this.adminPhone = adminPhone;
        this.adminEmployeeId = adminEmployeeId;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() == 0) {
            categoryRepository.saveAll(List.of(
                    new ExpenseCategory("Seeds", "Cost of certified seeds, saplings, and nursery plants"),
                    new ExpenseCategory("Fertilizers", "Organic manure, Urea, DAP, NPK, and micronutrients"),
                    new ExpenseCategory("Pesticides", "Insecticides, fungicides, herbicides, and bio-pesticides"),
                    new ExpenseCategory("Labour", "Daily wages for sowing, weeding, spraying, and harvesting"),
                    new ExpenseCategory("Irrigation", "Electricity bills, diesel pump fuel, drip maintenance"),
                    new ExpenseCategory("Machinery", "Tractor ploughing, rotavator, harvester rentals"),
                    new ExpenseCategory("Transport", "Loading, unloading, and transport to APMC Mandi")
            ));
        }

        List<CropMaster> catalog = List.of(
                    buildCatalog("Onion", "Vegetable", "Kharif / Rabi", 120, "Red & Black Loamy Soil", "High-demand bulb crop suitable for dry and semi-arid regions."),
                    buildCatalog("Paddy (Rice)", "Cereal", "Kharif", 135, "Alluvial & Clay Soil", "Staple cereal crop requiring assured irrigation."),
                    buildCatalog("Cotton", "Cash Crop", "Kharif", 160, "Black Cotton Soil", "Major fibre crop grown extensively in Karnataka and Andhra Pradesh."),
                    buildCatalog("Groundnut", "Oilseed", "Kharif / Rabi", 110, "Red Sandy Loam", "Nitrogen-fixing oilseed crop with good drought tolerance."),
                    buildCatalog("Maize", "Cereal", "Kharif / Rabi", 105, "Well-drained Loamy Soil", "Versatile grain and fodder crop with high yield potential."),
                    buildCatalog("Tomato", "Vegetable", "All Season", 95, "Red Loamy Soil", "Short-duration horticultural crop with strong market returns."),
                    buildCatalog("Ragi (Finger Millet)", "Millet", "Kharif", 110, "Red Sandy Loam", "Climate-resilient millet with established domestic demand."),
                    buildCatalog("Jowar (Sorghum)", "Millet", "Kharif / Rabi", 115, "Black Soil", "Low-water cereal suited to dryland cultivation."),
                    buildCatalog("Bajra (Pearl Millet)", "Millet", "Kharif", 85, "Sandy Loam", "Short-duration, heat-tolerant millet crop."),
                    buildCatalog("Tur (Arhar)", "Pulse", "Kharif", 165, "Well-drained Loamy Soil", "Pulse crop with domestic demand and soil-building benefits."),
                    buildCatalog("Soybean", "Oilseed", "Kharif", 100, "Black Soil", "Oilseed crop with broad processing and market use."),
                    buildCatalog("Turmeric", "High-value Spice", "Kharif", 240, "Red Loamy Soil", "High-value spice that can be dried and stored."),
                    buildCatalog("Ginger", "High-value Spice", "Kharif", 240, "Rich Loamy Soil", "High-value spice crop requiring well-drained soil."),
                    buildCatalog("Garlic", "High-value Spice", "Rabi", 150, "Well-drained Loamy Soil", "Storable spice crop with broad food-market demand."),
                    buildCatalog("Basmati Rice", "Specialty Grain", "Kharif", 150, "Alluvial Soil", "Premium specialty grain for domestic and export channels."),
                    buildCatalog("Pomegranate", "Commercial Horticulture", "All Season", 365, "Well-drained Loamy Soil", "Perennial fruit crop suited to managed irrigation."),
                    buildCatalog("Ashwagandha", "Medicinal & Aromatic", "Kharif", 180, "Sandy Loam", "Medicinal crop with growing processing demand."),
                    buildCatalog("Tulsi", "Medicinal & Aromatic", "All Season", 100, "Well-drained Loamy Soil", "Aromatic herb for wellness and essential-oil uses.")
            );
        for (CropMaster crop : catalog) {
            if (!cropMasterRepository.existsByCropNameIgnoreCase(crop.getCropName())) {
                cropMasterRepository.save(crop);
            }
        }

        bootstrapAdmin();
    }

    private void bootstrapAdmin() {
        String email = adminEmail == null ? "" : adminEmail.trim().toLowerCase();
        String password = adminPassword == null ? "" : adminPassword;
        if (email.isEmpty() && password.isEmpty()) return;
        if (email.isEmpty() || password.isEmpty()) {
            throw new IllegalStateException("Set both SMARTKRISHI_ADMIN_EMAIL and SMARTKRISHI_ADMIN_PASSWORD to bootstrap the administrator.");
        }
        if (password.length() < 12) {
            throw new IllegalStateException("SMARTKRISHI_ADMIN_PASSWORD must be at least 12 characters.");
        }

        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (!"ADMIN".equalsIgnoreCase(existing.getRole())) {
                throw new IllegalStateException("The configured administrator email belongs to a non-admin account.");
            }
            // The bootstrap secret is also the supported recovery path if the first
            // administrator was created with a different password. Keep the email
            // bound to an existing ADMIN account; never promote a farmer here.
            existing.setPasswordHash(passwordEncoder.encode(password));
            existing.setActive(true);
            existing.setDeleted(false);
            if (adminEmployeeId != null && !adminEmployeeId.isBlank()) existing.setEmployeeId(adminEmployeeId.trim());
            userRepository.save(existing);
            return;
        }

        User admin = new User();
        admin.setFullName(adminName == null || adminName.isBlank() ? "Platform Administrator" : adminName.trim());
        admin.setEmail(email);
        admin.setPhone(adminPhone == null ? "" : adminPhone.trim());
        if (adminEmployeeId != null && !adminEmployeeId.isBlank()) admin.setEmployeeId(adminEmployeeId.trim());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole("ADMIN");
        admin.setActive(true);
        admin.setDeleted(false);
        userRepository.save(admin);
    }

    private CropMaster buildCatalog(String name, String type, String season, int days, String soil, String desc) {
        CropMaster crop = new CropMaster();
        crop.setCropName(name);
        crop.setCropType(type);
        crop.setIdealSeason(season);
        crop.setDurationDays(days);
        crop.setRecommendedSoil(soil);
        crop.setDescription(desc);
        crop.setActive(true);
        return crop;
    }
}
