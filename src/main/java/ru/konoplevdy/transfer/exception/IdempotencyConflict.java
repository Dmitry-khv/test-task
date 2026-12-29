package ru.konoplevdy.transfer.exception;

/** Ключ уже использован для другого запроса. */
public class IdempotencyConflict extends RuntimeException {}
