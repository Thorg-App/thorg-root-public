package com.thorg.thorg.serverInterface.data.reply.annotation

/**
 * Documentation annotation that marks fields with conditional inclusion behavior in API responses.
 *
 * Fields marked with this annotation follow a specific pattern:
 * - If the field was explicitly requested in the API request, it will be included in the response
 *   even if the value is empty/null (e.g., `"incomingLinks": []`)
 * - If the field was NOT requested in the API request, it will be omitted from the response entirely.
 *
 * This allows API consumers to distinguish between:
 * 1. Field was not requested (field absent from response)
 * 2. Field was requested but has no data (field present with empty/null value)
 *
 * **Current Status:** This annotation is for documentation purposes only. The actual conditional
 * inclusion logic must be implemented separately using appropriate JSON serialization annotations
 * (e.g., `@JsonInclude(JsonInclude.Include.NON_NULL)`) and request-driven field selection logic.
 */
@Target(AnnotationTarget.PROPERTY, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class ConditionallyIncluded
