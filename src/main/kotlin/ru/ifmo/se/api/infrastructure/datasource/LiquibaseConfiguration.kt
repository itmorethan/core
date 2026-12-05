package ru.ifmo.se.api.infrastructure.datasource

import liquibase.integration.spring.SpringLiquibase
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import javax.sql.DataSource

@Configuration
class LiquibaseConfiguration {
    @Bean
    fun liquibase(
        @Qualifier("masterDataSource") masterDataSource: DataSource,
    ): SpringLiquibase =
        SpringLiquibase().apply {
            dataSource = masterDataSource
            changeLog = "classpath:db/changelog/db.changelog-master.xml"
        }
}
