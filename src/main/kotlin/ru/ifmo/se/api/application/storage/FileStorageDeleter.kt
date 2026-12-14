package ru.ifmo.se.api.application.storage

interface FileStorageDeleter {
    fun delete(s3key: String)
}
