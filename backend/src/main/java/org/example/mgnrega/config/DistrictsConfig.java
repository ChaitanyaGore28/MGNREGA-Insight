package org.example.mgnrega.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class DistrictsConfig {

    /**
     * Returns a list of districts for Maharashtra.
     * Each entry: { "code": "<district-code>", "name": "DISTRICT_NAME" }
     *
     * NOTE: update codes to match the codes you use for metrics (if you have specific codes).
     */
    @Bean
    public List<Map<String,String>> maharashtraDistricts() {
        return List.of(
                Map.of("code","1810","name","PUNE"),
                Map.of("code","1827","name","NAGPUR"),
                Map.of("code","1802","name","THANE"),
                Map.of("code","2001","name","MUMBAI"),
                Map.of("code","2002","name","MUMBAI SUBURBAN"),
                Map.of("code","2104","name","NASHIK"),
                Map.of("code","2105","name","AURANGABAD"),
                Map.of("code","2106","name","JALNA"),
                Map.of("code","2107","name","PARBHANI"),
                Map.of("code","2108","name","HINGOLI"),
                Map.of("code","2109","name","AKOLA"),
                Map.of("code","2110","name","BULDHANA"),
                Map.of("code","2111","name","AMRAVATI"),
                Map.of("code","2112","name","WARDHA"),
                Map.of("code","2113","name","NANDED"),
                Map.of("code","2114","name","OSMANABAD"),
                Map.of("code","2115","name","LATUR"),
                Map.of("code","2116","name","SOLAPUR"),
                Map.of("code","2117","name","SANGLI"),
                Map.of("code","2118","name","KOLHAPUR"),
                Map.of("code","2119","name","SATARA"),
                Map.of("code","2120","name","RATNAGIRI"),
                Map.of("code","2121","name","SINDHUDURG"),
                Map.of("code","2122","name","RAIGAD"),
                Map.of("code","2123","name","RAVIWAR"),
                Map.of("code","2124","name","GANDEVI")
                // add or correct codes as required for your dataset
        );
    }
}
