package com.offermap.location;

import com.offermap.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/locations")
public class LocationController {

    public record AreaInfo(String name, double latitude, double longitude) {
    }

    public record CityInfo(String name, String state, double latitude, double longitude, List<AreaInfo> areas) {
    }

    @GetMapping("/cities")
    public ResponseEntity<ApiResponse<List<CityInfo>>> getCities() {
        List<CityInfo> cities = List.of(
                new CityInfo(
                        "Nashik",
                        "Maharashtra",
                        19.9975,
                        73.7898,
                        List.of(
                                new AreaInfo("All Nashik", 19.9975, 73.7898),
                                new AreaInfo("College Road", 20.0063, 73.7582),
                                new AreaInfo("Gangapur Road", 20.0145, 73.7492),
                                new AreaInfo("Indira Nagar", 19.9748, 73.7811),
                                new AreaInfo("Pathardi Phata", 19.9565, 73.7662),
                                new AreaInfo("MG Road", 20.0021, 73.7859),
                                new AreaInfo("Panchavati", 20.0112, 73.7966),
                                new AreaInfo("Cidco", 19.9693, 73.7544),
                                new AreaInfo("Nashik Road", 19.9532, 73.8336),
                                new AreaInfo("Satpur", 20.0014, 73.7224),
                                new AreaInfo("Ambad", 19.9486, 73.7392),
                                new AreaInfo("Untwadi", 19.9918, 73.7606)
                        )
                ),
                new CityInfo(
                        "Pune",
                        "Maharashtra",
                        18.5204,
                        73.8567,
                        List.of(
                                new AreaInfo("All Pune", 18.5204, 73.8567),
                                new AreaInfo("FC Road", 18.5228, 73.8414),
                                new AreaInfo("Kothrud", 18.5074, 73.8077),
                                new AreaInfo("Viman Nagar", 18.5679, 73.9143)
                        )
                )
        );
        return ResponseEntity.ok(ApiResponse.ok(cities));
    }
}
