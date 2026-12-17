package com.smartkrishi.config;

import com.smartkrishi.entity.CropMaster;
import com.smartkrishi.entity.ExpenseCategory;
import com.smartkrishi.repository.CropMasterRepository;
import com.smartkrishi.repository.ExpenseCategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {
    private final ExpenseCategoryRepository categoryRepository;
    private final CropMasterRepository cropMasterRepository;

    public DataSeeder(ExpenseCategoryRepository categoryRepository,
                      CropMasterRepository cropMasterRepository) {
        this.categoryRepository = categoryRepository;
        this.cropMasterRepository = cropMasterRepository;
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

        if (cropMasterRepository.count() == 0) {
            List<CropMaster> catalog = List.of(
                    buildCatalog("Onion", "Vegetable", "Kharif / Rabi", 120, "Red & Black Loamy Soil", "High-demand bulb crop suitable for dry and semi-arid regions."),
                    buildCatalog("Paddy (Rice)", "Cereal", "Kharif", 135, "Alluvial & Clay Soil", "Staple cereal crop requiring assured irrigation."),
                    buildCatalog("Cotton", "Cash Crop", "Kharif", 160, "Black Cotton Soil", "Major fibre crop grown extensively in Karnataka and Andhra Pradesh."),
                    buildCatalog("Groundnut", "Oilseed", "Kharif / Rabi", 110, "Red Sandy Loam", "Nitrogen-fixing oilseed crop with good drought tolerance."),
                    buildCatalog("Maize", "Cereal", "Kharif / Rabi", 105, "Well-drained Loamy Soil", "Versatile grain and fodder crop with high yield potential."),
                    buildCatalog("Tomato", "Vegetable", "All Season", 95, "Red Loamy Soil", "Short-duration horticultural crop with strong market returns.")
            );
            cropMasterRepository.saveAll(catalog);
        }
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