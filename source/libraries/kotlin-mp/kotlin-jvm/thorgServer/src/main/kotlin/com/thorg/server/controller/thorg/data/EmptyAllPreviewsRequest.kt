package com.thorg.server.controller.thorg.data

import io.micronaut.serde.annotation.Serdeable

/** This is to get past the Unit not being able to be serializable. */
@Serdeable
class EmptyAllPreviewsRequest
