package com.example

import com.example.data.kernel.AiAgent
import com.example.data.kernel.AiStep
import com.example.data.kernel.AiWorld
import com.example.data.kernel.BbKey
import com.example.data.kernel.Blackboard
import com.example.data.kernel.BoundaryFault
import com.example.data.kernel.FixedRingBuffer
import com.example.data.kernel.Option
import com.example.data.kernel.StateId
import com.example.data.kernel.UtilityRule
import com.example.data.kernel.copeCatching
import com.example.data.kernel.getOrElse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopelandDominatusKernelTest {

    @Test
    fun `copeland primitives enforce Option CopeResult and FixedRingBuffer laws`() {
        val someOpt = Option.fromNullable("Wi-Fi 7")
        val noneOpt = Option.fromNullable<String>(null)
        assertTrue(someOpt.isSome)
        assertTrue(noneOpt.isNone)
        assertEquals("Wi-Fi 7!", someOpt.map { "$it!" }.getOrNull())
        assertEquals("Fallback", noneOpt.getOrElse { "Fallback" })

        val okRes = copeCatching("Wi-Fi", "TEST_OK") { 42 }
        assertTrue(okRes.isOk)
        assertEquals(42, okRes.getOrNull())

        val errRes = copeCatching("Wi-Fi", "TEST_ERR") {
            throw SecurityException("Location permission required")
        }
        assertTrue(errRes.isErr)
        assertEquals("TEST_ERR_PERMISSION", errRes.errorOrNull()?.code)

        val ring = FixedRingBuffer<Int>(3)
        ring.push(1)
        ring.push(2)
        ring.push(3)
        ring.push(4)
        assertEquals(listOf(4, 3, 2), ring.snapshot())
    }

    @Test
    fun `dominatus AiWorld executes HFSM Push Pop Wait Fail UtilityRule and versioned Blackboard`() {
        val keyCounter = BbKey<Int>("Test.Counter", "Int", "Test")
        val rootState = StateId("Root")
        val subState = StateId("SubTask")
        val urgentState = StateId("UrgentOverride")

        var triggerUrgent = false
        val bb = Blackboard()
        bb.register(keyCounter, Option.Some(0), "TestAgent")

        val agent = AiAgent(
            id = "TestAgent",
            domain = "Test",
            initialState = rootState,
            stateHandlers = mapOf(
                rootState to { world, _ ->
                    sequence {
                        world.blackboard.set(keyCounter, 1, "TestAgent")
                        yield(AiStep.Push(subState, "Start sub-routine"))
                        world.blackboard.set(keyCounter, 3, "TestAgent")
                        yield(AiStep.Fail(BoundaryFault(domain = "Test", code = "TEST_FAULT", message = "Simulated fault")))
                        yield(AiStep.Yield)
                    }
                },
                subState to { world, _ ->
                    sequence {
                        world.blackboard.set(keyCounter, 2, "TestAgent")
                        yield(AiStep.Wait(500L))
                        yield(AiStep.Pop("Done sub-routine"))
                    }
                },
                urgentState to { _, _ ->
                    sequence {
                        while (triggerUrgent) {
                            yield(AiStep.Yield)
                        }
                        yield(AiStep.Pop("Urgent cleared"))
                    }
                }
            ),
            utilityRules = listOf(
                UtilityRule(
                    id = "Test.Urgent",
                    targetState = urgentState,
                    reason = "Urgent flag high",
                    pushAsSubState = true
                ) { _, _ -> if (triggerUrgent) 0.99f else 0f }
            )
        )

        val world = AiWorld(blackboard = bb)
        world.registerAgent(agent)

        // Tick 1: Boots Root -> sets 1 -> Push(SubTask) -> sets 2 -> Wait(500ms)
        world.tick(250L)
        assertEquals(subState, agent.activeState)
        assertEquals(listOf(rootState, subState), agent.stateStackIds())
        assertEquals(2, bb.get(keyCounter).getOrNull())
        assertEquals(2L, bb.revisionOf(keyCounter))
        assertEquals(500L, agent.waitRemainingMs)

        // Tick 2: Still waiting (250ms left)
        world.tick(250L)
        assertEquals(subState, agent.activeState)
        assertEquals(250L, agent.waitRemainingMs)

        // Tick 3: Wait finishes -> SubTask Pops -> Root resumes -> sets 3 -> Fail(TEST_FAULT)
        world.tick(250L)
        assertEquals(rootState, agent.activeState)
        assertEquals(3, bb.get(keyCounter).getOrNull())
        assertFalse(world.diagnostics.value.agents.first().latestResultOk)
        assertEquals("TEST_FAULT", world.diagnostics.value.recentFaults.first().code)

        // Tick 4: UtilityRule preempts with UrgentOverride sub-state
        triggerUrgent = true
        world.tick(250L)
        assertEquals(urgentState, agent.activeState)
        assertEquals(listOf(rootState, urgentState), agent.stateStackIds())
        assertEquals("Test.Urgent", world.diagnostics.value.agents.first().winningUtilityRule.getOrNull())

        // Tick 5: Clearing flag lets UrgentOverride pop back to Root
        triggerUrgent = false
        world.tick(250L)
        assertEquals(rootState, agent.activeState)

        // Clearing faults restores nominal status
        world.clearFaults()
        assertTrue(world.diagnostics.value.recentFaults.isEmpty())
        assertTrue(world.diagnostics.value.agents.first().latestResultOk)
    }
}
