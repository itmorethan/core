package ru.ifmo.se.api.domain.recruitment

enum class ApplicationStatus {
    NEW,
    REVIEW,
    CONTEST,
    INTERVIEW,
    OFFER,
    REJECTED,
    ;

    val isScreening: Boolean
        get() = this == NEW || this == REVIEW

    val hasContestAccess: Boolean
        get() = this == CONTEST || this == INTERVIEW || this == OFFER

    val locksDocuments: Boolean
        get() = this != NEW

    val isActive: Boolean
        get() = this != OFFER && this != REJECTED
}
