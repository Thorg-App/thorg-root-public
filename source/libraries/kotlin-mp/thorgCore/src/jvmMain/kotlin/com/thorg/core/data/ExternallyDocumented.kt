package com.thorg.core.data

import com.asgard.core.thorgSpecific.data.ThorgDocNoteId

/**
 * Interface which states that particular class/interface is
 * tied to externally available documentation.
 *
 * Use case: if there are issues with particular class we can refer to generally
 * relevant documentation easier by providing
 * */
interface ExternallyDocumented {
  val docId: ThorgDocNoteId
}
