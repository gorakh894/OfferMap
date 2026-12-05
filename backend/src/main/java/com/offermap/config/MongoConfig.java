package com.offermap.config;

import com.offermap.mall.Mall;
import com.offermap.shop.Shop;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeospatialIndex;
import org.springframework.data.mongodb.core.index.IndexInfo;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MongoConfig {

    @Bean
    @ConditionalOnBean(MongoTemplate.class)
    public ApplicationRunner ensureMongoGeoIndexes(MongoTemplate mongoTemplate) {
        return args -> {
            ensure2dSphereIfMissing(mongoTemplate, Shop.class, "idx_shops_location_2dsphere");
            ensure2dSphereIfMissing(mongoTemplate, Mall.class, "idx_malls_location_2dsphere");
        };
    }

    private void ensure2dSphereIfMissing(MongoTemplate mongoTemplate, Class<?> entityClass, String indexName) {
        try {
            boolean hasGeo = mongoTemplate.indexOps(entityClass).getIndexInfo().stream()
                    .map(IndexInfo::getIndexFields)
                    .flatMap(java.util.Collection::stream)
                    .anyMatch(f -> "location".equals(f.getKey()));
            if (!hasGeo) {
                mongoTemplate.indexOps(entityClass).ensureIndex(
                        new GeospatialIndex("location").named(indexName).typed(GeoSpatialIndexType.GEO_2DSPHERE)
                );
            }
        } catch (Exception ex) {
            log.warn("Could not ensure 2dsphere index on {}: {}", entityClass.getSimpleName(), ex.getMessage());
        }
    }
}
