package ru.ifmo.se.api.application.person

import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.Resume

data class ResumeOverview(
    val resume: Resume,
    val activeApplicationCount: Int,
)

data class FormOverview(
    val form: Form,
    val activeApplicationCount: Int,
    val editable: Boolean,
)
