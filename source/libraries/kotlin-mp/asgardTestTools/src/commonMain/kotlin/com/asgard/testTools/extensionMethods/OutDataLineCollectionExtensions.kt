package com.asgard.testTools.extensionMethods

import com.asgard.core.data.value.ValType
import com.asgard.core.data.value.hasType
import com.asgard.core.extensions.firstAndOnly
import com.asgard.core.out.data.OutDataLine
import com.asgard.testTools.describe_spec.data.ExpectedOrder

fun Collection<OutDataLine>.assertContain(str: String) {
  val found = this.any { it.toJson().contains(str) }

  if (!found) {
    throw AssertionError("Expected to find str=[$str] in one of the OutDataLines, but did not.")
  }
}

fun Collection<OutDataLine>.verifyFunctionMarkerOrder(expectedOrder: ExpectedOrder) {
  val expectedFunctionMarkers: List<String> = expectedOrder.expectedOrder

  val actualMarkers =
    this
      .filter { it.values.hasType(ValType.FUNCTION_MARKER) }
      .map { it.values.firstAndOnly { v -> v.valType == ValType.FUNCTION_MARKER } }
      .map { it.value }
      .filter { expectedFunctionMarkers.contains(it) }

  // verify equals exactly
  if (actualMarkers != expectedFunctionMarkers) {
    throw AssertionError(
      "Expected function markers to be in expected_order=[$expectedFunctionMarkers] but were in actual_order=[$actualMarkers]. Why? ${expectedOrder.why}",
    )
  }
}
