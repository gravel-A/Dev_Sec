package com.example.democyber.model;

/**
 * Represents a simple task item managed by the API.
 */
public record Task(long id, String title, boolean completed) {
}
