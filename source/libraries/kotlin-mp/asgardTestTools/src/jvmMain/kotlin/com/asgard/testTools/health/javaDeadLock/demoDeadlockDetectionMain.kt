package com.asgard.testTools.health.javaDeadLock

/**
 * Demonstrates JVM‑thread deadlock detection via JavaThreadDeadlockHealthVerifier.
 */
private suspend fun demoDeadlockDetection() {
  val verifier = JavaThreadDeadlockHealthVerifier()

  // — SUCCESS CASE: no deadlock occurs —
  println("▶ Running verification with no deadlock")
  verifier.verify()
  println("✅ Verification passed (no JVM thread deadlock)\n")

  // — FAILURE CASE: intentionally create a deadlock —
  println("▶ Spawning two threads that deadlock on two locks")
  val lockA = Any()
  val lockB = Any()

  val thread1 =
    Thread {
      synchronized(lockA) {
        Thread.sleep(100)
        synchronized(lockB) { }
      }
    }.apply { name = "Thread‑1" }

  val thread2 =
    Thread {
      synchronized(lockB) {
        Thread.sleep(100)
        synchronized(lockA) { }
      }
    }.apply { name = "Thread‑2" }

  thread1.start()
  thread2.start()

  // Give threads time to deadlock
  Thread.sleep(300)

  println("▶ Running verification after deadlock should have formed")
  try {
    verifier.verify()
    throw RuntimeException("❌ Verification should have failed due to deadlock")
  } catch (ex: DeadlockDetectedException) {
    println("🚨 Expected failure detected: ${ex.message}")
  } finally {
    // Cleanup: interrupt threads so JVM can exit
    thread1.interrupt()
    thread2.interrupt()
  }
}

private suspend fun main() = demoDeadlockDetection()
