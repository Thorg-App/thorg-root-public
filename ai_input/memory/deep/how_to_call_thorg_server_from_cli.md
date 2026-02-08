---
desc: "How to call thorg server from CLI."
---

If you started thorg server you must know the `THORG_SERVER_PORT` that you used for starting the thorg server. 

This will be used by commands to call thorg server. 

The following directory contains scripts that can be used to interact with thorg server `${THORG_ROOT:?}/shell/scripts/thorg_cli` through CURL operation. If you would like to call an endpoint that does not have a CURL wrapper already you can craft one and give thorg server a direct call.

You can find the endpoints in server ${THORG_KOTLIN_MP_ROOT:?}/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ServerInterfaceConstants.kt (if this file moved look it up by `anchor_point.APukcw953CrJsXd0ppaL5vva.E`).


