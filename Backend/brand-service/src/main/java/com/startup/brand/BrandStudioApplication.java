package com.startup.brand;

import com.startup.brand.entity.AssetType;
import com.startup.brand.entity.Brand;
import com.startup.brand.entity.BrandAsset;
import com.startup.brand.repository.BrandAssetRepository;
import com.startup.brand.repository.BrandRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
@EnableDiscoveryClient
public class BrandStudioApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrandStudioApplication.class, args);
    }

    @Bean
    CommandLineRunner initBrandData(BrandRepository brandRepo, BrandAssetRepository assetRepo) {
        return args -> {
            if (brandRepo.count() == 0) {
                // Marque 1 : Artisanat Carthage (Tunisie)
                Brand b1 = new Brand(1L, "Artisanat Carthage", "L'authenticite du fait main tunisien",
                        "Creation et valorisation des produits artisanaux et poteries de Sejnane", "seller@esprit.tn");
                b1.setPrimaryColor("#1D3557");
                b1.setSecondaryColor("#457B9D");
                b1.setAccentColor("#E63946");
                b1.setBackgroundColor("#F1FAEE");
                b1.setFontHeading("Playfair Display");
                b1.setFontBody("Inter");
                b1.setBrandVoice("Traditionnel, Raffine, Authentique");
                b1.setLogoUrl("https://cdn.saas-awd.tn/brands/carthage-logo.svg");
                Brand savedB1 = brandRepo.save(b1);

                assetRepo.saveAll(List.of(
                        new BrandAsset(savedB1, "Logo Vectoriel SVG", AssetType.LOGO, "https://cdn.saas-awd.tn/brands/carthage-logo.svg", 45200L, "image/svg+xml"),
                        new BrandAsset(savedB1, "Banniere Header E-Shop", AssetType.BANNER, "https://cdn.saas-awd.tn/brands/carthage-banner.png", 280000L, "image/png"),
                        new BrandAsset(savedB1, "Favicon Web", AssetType.FAVICON, "https://cdn.saas-awd.tn/brands/favicon.ico", 15000L, "image/x-icon")
                ));

                // Marque 2 : Atlas Tech Hub (Maroc)
                Brand b2 = new Brand(2L, "Atlas Tech Hub", "L'equipement des createurs digitaux",
                        "Distribution de peripheriques et solutions tech pour freelances", "seller@esprit.tn");
                b2.setPrimaryColor("#0F172A");
                b2.setSecondaryColor("#2563EB");
                b2.setAccentColor("#38BDF8");
                b2.setBackgroundColor("#F8FAFC");
                b2.setFontHeading("Poppins");
                b2.setFontBody("Roboto");
                b2.setBrandVoice("Dynamique, Fiable, Haute Performance");
                b2.setLogoUrl("https://cdn.saas-awd.tn/brands/atlas-logo.svg");
                Brand savedB2 = brandRepo.save(b2);

                assetRepo.save(new BrandAsset(savedB2, "Logo Principal Minimaliste", AssetType.LOGO, "https://cdn.saas-awd.tn/brands/atlas-logo.svg", 32000L, "image/svg+xml"));
            }
        };
    }
}
