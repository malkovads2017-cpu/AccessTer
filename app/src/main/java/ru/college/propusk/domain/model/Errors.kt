package ru.college.propusk.domain.model

class AccessDeniedException(message: String) : Exception(message)

class PassNotFoundException(id: Long) : Exception("Пропуск с кодом $id не найден")

class WrongStatusException(message: String) : Exception(message)
