package com.thorg.server.config

import com.thorg.core.kernel.logic.noteCreation.ExistingNoteForNavigation
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReply
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityReason
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest
import com.thorg.core.shared.vsc.NativeEditorChangeApiResponse
import com.thorg.core.shared.vsc.NativeEditorChangeStatus
import com.thorg.core.shared.vsc.WebviewEditorChangeApiResponse
import com.thorg.core.shared.vsc.WebviewEditorChangeStatus
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse
import com.thorg.core.shared.vsc.WikiLinkCompletionItem
import io.micronaut.context.annotation.Factory
import io.micronaut.serde.annotation.SerdeImport

/**
 * Micronaut Serde configuration for classes that use kotlinx @Serializable
 * but need Micronaut serialization support.
 *
 * Classes imported here get Serde introspection generated at compile time,
 * allowing them to be serialized/deserialized by Micronaut's JSON handling.
 *
 * Note: Uses @Factory instead of @Singleton due to Micronaut KSP bug #276
 * where @SerdeImport on @Singleton classes fails to generate META-INF
 * BeanIntrospectionReference entries needed for runtime discovery.
 */
@SerdeImport(ExistingNoteForNavigation::class)
@SerdeImport(NoteCreationEligibilityApiReply::class)
@SerdeImport(NoteCreationEligibilityReason::class)
@SerdeImport(NativeEditorChangeApiResponse::class)
@SerdeImport(NativeEditorChangeStatus::class)
@SerdeImport(WebviewEditorChangeApiResponse::class)
@SerdeImport(WebviewEditorChangeStatus::class)
@SerdeImport(MarkdownNativeEditorChangeApiRequest::class)
@SerdeImport(MarkdownThorgWYSIWYGEditorChangeApiRequest::class)
@SerdeImport(WikiLinkAutoCompleteApiRequest::class)
@SerdeImport(WikiLinkAutoCompleteApiResponse::class)
@SerdeImport(WikiLinkCompletionItem::class)
@Factory
class SerdeConfiguration
