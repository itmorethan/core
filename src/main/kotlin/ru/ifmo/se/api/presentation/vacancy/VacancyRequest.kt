package ru.ifmo.se.api.presentation.vacancy

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import ru.ifmo.se.api.presentation.common.ValidCity
import java.util.UUID

data class VacancyRequest(
    @field:NotBlank
    @field:Size(min = 1, max = 255)
    val title: String,
    @field:Size(max = 300)
    val summary: String? = null,
    @field:NotBlank
    val description: String,
    @field:Size(max = 255)
    @field:ValidCity
    val city: String? = null,
    @field:PositiveOrZero
    val salaryFrom: Int? = null,
    @field:PositiveOrZero
    val salaryTo: Int? = null,
    @field:Min(0)
    @field:Max(50)
    val experienceFrom: Int? = null,
    @field:Min(0)
    @field:Max(50)
    val experienceTo: Int? = null,
    val skillIds: List<UUID> = emptyList(),
)
