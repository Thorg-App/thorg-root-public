package com.thorg.core.kernel.impl.internalApi.vsc

import com.thorg.core.kernel.internalApi.vsc.ThorgMarkdownEditorModel
import com.thorg.core.kernel.internalApi.vsc.VSCInternalAPI
import com.thorg.core.kernel.internalApi.vsc.WikiLinkAutoCompleteModel
import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolverModel

/**
 * Implementation of [VSCInternalAPI].
 *
 * Thin container class that holds VSCode-related internal API components.
 */
class VSCInternalAPIImpl(
    override val activeMarkdownEditor: ThorgMarkdownEditorModel,
    override val wikiLinkAutoComplete: WikiLinkAutoCompleteModel,
    override val wikiLinkResolver: WikiLinkResolverModel,
) : VSCInternalAPI
