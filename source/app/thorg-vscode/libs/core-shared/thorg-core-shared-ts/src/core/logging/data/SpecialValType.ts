/**
 * Special ValType constants for thorg-specific error and doc note types.
 * These are used for runtime string comparison to detect special types.
 */
export const SpecialValType = {
  Client: {
    /**
     * [CLIENT_DOC_NOTE_ID](thorg://notes/duwv9ry0xf6o3muvqwr9d3i)
     *
     * @AnchorPoint("anchor_point.KNdeykIFSxx6y8IBNANOKbmn.E")
     * */
    DOC_NOTE_ID: "CLIENT_DOC_NOTE_ID",

    /**
     * [ERROR_TS](thorg://notes/vjlrnryc95si2s683p4mxx4) -
     * special ValType as it will have special processing.
     *
     * NOTE: Do not use this type directly to create [Val], only use it indirectly
     * through abstractions as [ValError]
     *
     * @AnchorPoint("anchor_point.mpyx4hEGSQLisQMoR6qaHvfP.E")*/
    ERROR_TS: "ERROR_TS"
  },
  Server: {
    /**
     * [SERVER_DOC_NOTE_ID (ValType)](thorg://notes/2eezkrybzpjize3tij0uf5s)
     *
     * @AnchorPoint("anchor_point.k2WKjreqWlgsXzLRalbpNa9f.E")
     *  */
    DOC_NOTE_ID: "SERVER_DOC_NOTE_ID",

    /**
     * [THROWABLE_KT](thorg://notes/jmiobqvqgc5w6hvnlxkem05)
     *
     * @AnchorPoint("anchor_point.XqhnenbT6rsihwA1MiNeQSn2.E") */
    THROWABLE_KT: "THROWABLE_KT",
  }
};
