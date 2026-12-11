package com.example.data.kernel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * Nominal state identifier inside a Dominatus Hierarchical Finite State Machine (HFSM).
 */
@JvmInline
value class StateId(val name: String) {
    override fun toString(): String = name
}

/**
 * Dominatus iterator flow-control step yielded by an agent's HFSM state sequence.
 */
sealed interface AiStep {
    /** Pause until the next kernel tick. */
    data object Yield : AiStep

    /** Suspend this state frame for [durationMs] milliseconds of kernel time. */
    data class Wait(val durationMs: Long) : AiStep

    /** Replace the top frame on the agent's HFSM stack with [target]. */
    data class Goto(val target: StateId, val reason: String = "") : AiStep

    /** Push a hierarchical sub-state [target] onto the agent's HFSM stack. */
    data class Push(val target: StateId, val reason: String = "") : AiStep

    /** Pop the current sub-state off the stack and resume the parent state. */
    data class Pop(val reason: String = "") : AiStep

    /** Record a Copeland [BoundaryFault] without terminating the agent. */
    data class Fail(val fault: BoundaryFault) : AiStep
}

/**
 * Strongly typed Dominatus Blackboard key.
 */
data class BbKey<T : Any>(
    val name: String,
    val typeTag: String,
    val domain: String,
    val formatter: (T) -> String = { it.toString() }
)

/**
 * Immutable UI-safe snapshot of a single Blackboard slot.
 */
data class BlackboardEntrySnapshot(
    val keyName: String,
    val typeTag: String,
    val domain: String,
    val revision: Long,
    val writerAgent: String,
    val updatedAtFormatted: String,
    val valuePreview: String,
    val isPresent: Boolean
)

/**
 * Versioned, thread-safe Dominatus Blackboard repository.
 * Every write increments a monotonic revision counter and stores writer attribution.
 */
class Blackboard {
    private data class Slot(
        val key: BbKey<Any>,
        val optionValue: Option<Any>,
        val revision: Long,
        val writerAgent: String,
        val updatedAtMs: Long
    )

    private val slots = LinkedHashMap<String, Slot>()
    private val globalRevisionCounter = AtomicLong(0L)

    @Suppress("UNCHECKED_CAST")
    @Synchronized
    fun <T : Any> register(key: BbKey<T>, initialValue: Option<T> = Option.None, writer: String = "Kernel") {
        if (!slots.containsKey(key.name)) {
            slots[key.name] = Slot(
                key = key as BbKey<Any>,
                optionValue = initialValue as Option<Any>,
                revision = 0L,
                writerAgent = writer,
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    @Synchronized
    fun <T : Any> set(key: BbKey<T>, value: T, writer: String): Long {
        return setOption(key, Option.Some(value), writer)
    }

    @Suppress("UNCHECKED_CAST")
    @Synchronized
    fun <T : Any> setOption(key: BbKey<T>, option: Option<T>, writer: String): Long {
        val existing = slots[key.name]
        if (existing != null && existing.optionValue == option) {
            return existing.revision
        }
        val nextRev = (existing?.revision ?: 0L) + 1L
        globalRevisionCounter.incrementAndGet()
        slots[key.name] = Slot(
            key = key as BbKey<Any>,
            optionValue = option as Option<Any>,
            revision = nextRev,
            writerAgent = writer,
            updatedAtMs = System.currentTimeMillis()
        )
        return nextRev
    }

    @Suppress("UNCHECKED_CAST")
    @Synchronized
    fun <T : Any> get(key: BbKey<T>): Option<T> {
        val slot = slots[key.name] ?: return Option.None
        return slot.optionValue as Option<T>
    }

    fun <T : Any> getOrDefault(key: BbKey<T>, defaultValue: T): T =
        get(key).getOrElse { defaultValue }

    @Synchronized
    fun revisionOf(key: BbKey<*>): Long = slots[key.name]?.revision ?: 0L

    fun totalRevisions(): Long = globalRevisionCounter.get()

    @Synchronized
    fun snapshotEntries(): List<BlackboardEntrySnapshot> {
        return slots.values.map { slot ->
            val preview = when (val opt = slot.optionValue) {
                is Option.Some -> slot.key.formatter(opt.value)
                Option.None -> "None"
            }
            BlackboardEntrySnapshot(
                keyName = slot.key.name,
                typeTag = slot.key.typeTag,
                domain = slot.key.domain,
                revision = slot.revision,
                writerAgent = slot.writerAgent,
                updatedAtFormatted = KernelClockFormatter.format(slot.updatedAtMs),
                valuePreview = preview,
                isPresent = slot.optionValue.isSome
            )
        }
    }
}

/**
 * Declarative Dominatus utility scoring rule for priority-based HFSM preemption.
 */
data class UtilityRule(
    val id: String,
    val targetState: StateId,
    val reason: String,
    val pushAsSubState: Boolean = false,
    val minScoreToTrigger: Float = 0.75f,
    val evaluate: (world: AiWorld, agent: AiAgent) -> Float
)

data class StateTransitionEntry(
    val id: Long,
    val tick: Long,
    val timestampFormatted: String,
    val agentId: String,
    val operation: String, // "BOOT", "GOTO", "PUSH", "POP", "UTILITY_GOTO", "UTILITY_PUSH"
    val fromState: String,
    val toState: String,
    val stackDepth: Int,
    val reason: String
)

data class AgentDiagnosticSnapshot(
    val agentId: String,
    val domain: String,
    val activeState: String,
    val stateStack: List<String>,
    val lastStep: String,
    val winningUtilityRule: Option<String>,
    val winningUtilityScore: Float,
    val waitRemainingMs: Long,
    val latestResultOk: Boolean,
    val latestFaultSummary: Option<String>,
    val totalTransitions: Long
)

data class KernelDiagnosticsSnapshot(
    val tickCount: Long = 0L,
    val tickIntervalMs: Long = 250L,
    val isPaused: Boolean = false,
    val uptimeSeconds: Long = 0L,
    val totalBlackboardRevisions: Long = 0L,
    val demoModeActive: Boolean = false,
    val agents: List<AgentDiagnosticSnapshot> = emptyList(),
    val blackboardEntries: List<BlackboardEntrySnapshot> = emptyList(),
    val recentTransitions: List<StateTransitionEntry> = emptyList(),
    val recentFaults: List<BoundaryFault> = emptyList()
)

typealias StateHandler = (world: AiWorld, agent: AiAgent) -> Sequence<AiStep>

/**
 * Autonomous Dominatus HFSM agent managed by [AiWorld].
 */
class AiAgent(
    val id: String,
    val domain: String,
    val initialState: StateId,
    private val stateHandlers: Map<StateId, StateHandler>,
    val utilityRules: List<UtilityRule> = emptyList()
) {
    private data class StateFrame(
        val stateId: StateId,
        val iterator: Iterator<AiStep>
    )

    private val stack = ArrayDeque<StateFrame>()
    private val inbox = ArrayDeque<Any>()

    var waitRemainingMs: Long = 0L
        internal set
    var lastStepLabel: String = "BOOT"
        internal set
    var winningUtilityRule: Option<String> = Option.None
        internal set
    var winningUtilityScore: Float = 0f
        internal set
    var latestFault: Option<BoundaryFault> = Option.None
        internal set
    var totalTransitions: Long = 0L
        internal set

    val activeState: StateId
        get() = stack.lastOrNull()?.stateId ?: initialState

    fun stateStackIds(): List<StateId> = stack.map { it.stateId }

    fun hasStateOnStack(stateId: StateId): Boolean = stack.any { it.stateId == stateId }

    @Synchronized
    fun enqueue(command: Any) {
        inbox.addLast(command)
    }

    @Synchronized
    fun pollCommand(): Option<Any> {
        return if (inbox.isEmpty()) Option.None else Option.Some(inbox.removeFirst())
    }

    @PublishedApi
    @Synchronized
    internal fun pollCommandMatching(predicate: (Any) -> Boolean): Option<Any> {
        val match = inbox.firstOrNull(predicate) ?: return Option.None
        inbox.remove(match)
        return Option.Some(match)
    }

    @PublishedApi
    @Synchronized
    internal fun hasCommandMatching(predicate: (Any) -> Boolean): Boolean {
        return inbox.any(predicate)
    }

    inline fun <reified T : Any> pollCommandOfType(): Option<T> {
        return pollCommandMatching { it is T }.map { it as T }
    }

    inline fun <reified T : Any> hasPendingCommand(): Boolean {
        return hasCommandMatching { it is T }
    }

    fun clearFault() {
        latestFault = Option.None
    }

    internal fun ensureBooted(world: AiWorld) {
        if (stack.isEmpty()) {
            val handler = stateHandlers[initialState]
                ?: error("Missing state handler for initial state $initialState in agent $id")
            stack.addLast(StateFrame(initialState, handler(world, this).iterator()))
            world.recordTransition(
                agent = this,
                operation = "BOOT",
                fromState = "NONE",
                toState = initialState.name,
                reason = "Agent initialized"
            )
        }
    }

    internal fun resetToState(world: AiWorld, target: StateId, operation: String, reason: String) {
        val from = activeState.name
        val handler = stateHandlers[target] ?: return
        stack.clear()
        stack.addLast(StateFrame(target, handler(world, this).iterator()))
        waitRemainingMs = 0L
        world.recordTransition(this, operation, from, target.name, reason)
    }

    internal fun gotoState(world: AiWorld, target: StateId, operation: String, reason: String) {
        val from = activeState.name
        val handler = stateHandlers[target] ?: return
        if (stack.isNotEmpty()) {
            stack.removeLast()
        }
        stack.addLast(StateFrame(target, handler(world, this).iterator()))
        waitRemainingMs = 0L
        world.recordTransition(this, operation, from, target.name, reason)
    }

    internal fun pushState(world: AiWorld, target: StateId, operation: String, reason: String) {
        val from = activeState.name
        val handler = stateHandlers[target] ?: return
        stack.addLast(StateFrame(target, handler(world, this).iterator()))
        waitRemainingMs = 0L
        world.recordTransition(this, operation, from, target.name, reason)
    }

    internal fun popState(world: AiWorld, reason: String) {
        val from = activeState.name
        if (stack.size > 1) {
            stack.removeLast()
            waitRemainingMs = 0L
            world.recordTransition(this, "POP", from, activeState.name, reason)
        } else {
            // Re-enter initial state if popping the root frame
            resetToState(world, initialState, "POP", reason)
        }
    }

    internal fun step(world: AiWorld, deltaMs: Long) {
        ensureBooted(world)

        // 1. Evaluate Dominatus Utility Rules for declarative preemption
        var bestRule: UtilityRule? = null
        var bestScore = 0f
        for (rule in utilityRules) {
            val score = rule.evaluate(world, this).coerceIn(0f, 1f)
            if (score > bestScore) {
                bestScore = score
                bestRule = rule
            }
        }
        winningUtilityScore = bestScore
        winningUtilityRule = Option.fromNullable(bestRule?.id)

        if (bestRule != null && bestScore >= bestRule.minScoreToTrigger) {
            val alreadyInTarget = activeState == bestRule.targetState
            if (!alreadyInTarget) {
                if (bestRule.pushAsSubState) {
                    if (!hasStateOnStack(bestRule.targetState)) {
                        pushState(world, bestRule.targetState, "UTILITY_PUSH", bestRule.reason)
                        lastStepLabel = "UTILITY_PUSH(${bestRule.targetState.name})"
                    }
                } else {
                    gotoState(world, bestRule.targetState, "UTILITY_GOTO", bestRule.reason)
                    lastStepLabel = "UTILITY_GOTO(${bestRule.targetState.name})"
                }
            }
        }

        // 2. Decrement active Wait timer unless a command is queued to wake immediately
        if (waitRemainingMs > 0L) {
            waitRemainingMs = (waitRemainingMs - deltaMs).coerceAtLeast(0L)
            if (waitRemainingMs > 0L && !hasAnyPendingCommands()) {
                lastStepLabel = "Wait(${waitRemainingMs}ms)"
                return
            }
        }

        // 3. Advance iterator up to a bounded micro-step budget to avoid infinite loops
        var microSteps = 0
        while (microSteps < 8 && stack.isNotEmpty()) {
            microSteps++
            val frame = stack.last()
            if (!frame.iterator.hasNext()) {
                if (stack.size > 1) {
                    popState(world, "Sub-state completed")
                    lastStepLabel = "Pop(completed)"
                    continue
                } else {
                    // Restart root state iterator seamlessly
                    val handler = stateHandlers[frame.stateId] ?: break
                    stack.removeLast()
                    stack.addLast(StateFrame(frame.stateId, handler(world, this).iterator()))
                    lastStepLabel = "Yield(loop)"
                    break
                }
            }

            when (val step = frame.iterator.next()) {
                AiStep.Yield -> {
                    lastStepLabel = "Yield"
                    break
                }
                is AiStep.Wait -> {
                    waitRemainingMs = step.durationMs.coerceAtLeast(0L)
                    lastStepLabel = "Wait(${step.durationMs}ms)"
                    break
                }
                is AiStep.Goto -> {
                    lastStepLabel = "Goto(${step.target.name})"
                    gotoState(world, step.target, "GOTO", step.reason)
                }
                is AiStep.Push -> {
                    lastStepLabel = "Push(${step.target.name})"
                    pushState(world, step.target, "PUSH", step.reason)
                }
                is AiStep.Pop -> {
                    lastStepLabel = "Pop"
                    popState(world, step.reason)
                }
                is AiStep.Fail -> {
                    lastStepLabel = "Fail(${step.fault.code})"
                    latestFault = Option.Some(step.fault)
                    world.recordFault(step.fault)
                    break
                }
            }
        }
    }

    @Synchronized
    private fun hasAnyPendingCommands(): Boolean = inbox.isNotEmpty()

    internal fun toDiagnosticSnapshot(): AgentDiagnosticSnapshot {
        val stackNames = if (stack.isEmpty()) listOf(initialState.name) else stack.map { it.stateId.name }
        return AgentDiagnosticSnapshot(
            agentId = id,
            domain = domain,
            activeState = activeState.name,
            stateStack = stackNames,
            lastStep = lastStepLabel,
            winningUtilityRule = winningUtilityRule,
            winningUtilityScore = winningUtilityScore,
            waitRemainingMs = waitRemainingMs,
            latestResultOk = latestFault.isNone,
            latestFaultSummary = latestFault.map { "${it.code}: ${it.message}" },
            totalTransitions = totalTransitions
        )
    }
}

/**
 * Deterministic single-writer Dominatus runtime kernel executing registered [AiAgent]s
 * against a shared versioned [Blackboard].
 */
class AiWorld(
    val tickIntervalMs: Long = 250L,
    val blackboard: Blackboard = Blackboard(),
    private val onAfterTick: (AiWorld) -> Unit = {}
) {
    private val agents = LinkedHashMap<String, AiAgent>()
    private val transitionLog = FixedRingBuffer<StateTransitionEntry>(120)
    private val faultLog = FixedRingBuffer<BoundaryFault>(60)

    private val nextTransitionId = AtomicLong(1L)
    private val nextFaultId = AtomicLong(1L)
    private val startEpochMs = System.currentTimeMillis()

    private var tickCount: Long = 0L
    private var isPaused: Boolean = false
    private var demoModeFlag: Boolean = false

    private val kernelScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private var loopJob: Job? = null

    private val _diagnostics = MutableStateFlow(KernelDiagnosticsSnapshot(tickIntervalMs = tickIntervalMs))
    val diagnostics: StateFlow<KernelDiagnosticsSnapshot> = _diagnostics.asStateFlow()

    @Synchronized
    fun registerAgent(agent: AiAgent) {
        agents[agent.id] = agent
    }

    @Synchronized
    fun enqueueCommand(agentId: String, command: Any) {
        agents[agentId]?.enqueue(command)
    }

    @Synchronized
    fun setDemoModeFlag(enabled: Boolean) {
        demoModeFlag = enabled
    }

    fun isDemoMode(): Boolean = demoModeFlag

    @Synchronized
    fun setPaused(paused: Boolean) {
        isPaused = paused
        publishDiagnostics()
    }

    @Synchronized
    fun togglePaused(): Boolean {
        isPaused = !isPaused
        publishDiagnostics()
        return isPaused
    }

    fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = kernelScope.launch {
            // Immediate initial boot tick
            tick(tickIntervalMs)
            while (isActive) {
                delay(tickIntervalMs)
                if (!isPaused) {
                    tick(tickIntervalMs)
                }
            }
        }
    }

    fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    fun stepOnce() {
        kernelScope.launch {
            tick(tickIntervalMs)
        }
    }

    fun requestImmediateTick() {
        kernelScope.launch {
            if (!isPaused) {
                tick(0L)
            }
        }
    }

    @Synchronized
    fun tick(deltaMs: Long = tickIntervalMs) {
        tickCount++
        for (agent in agents.values) {
            agent.step(this, deltaMs)
        }
        onAfterTick(this)
        publishDiagnostics()
    }

    @Synchronized
    internal fun recordTransition(
        agent: AiAgent,
        operation: String,
        fromState: String,
        toState: String,
        reason: String
    ) {
        agent.totalTransitions++
        transitionLog.push(
            StateTransitionEntry(
                id = nextTransitionId.getAndIncrement(),
                tick = tickCount,
                timestampFormatted = KernelClockFormatter.format(System.currentTimeMillis()),
                agentId = agent.id,
                operation = operation,
                fromState = fromState,
                toState = toState,
                stackDepth = agent.stateStackIds().size,
                reason = reason
            )
        )
    }

    @Synchronized
    fun recordFault(fault: BoundaryFault) {
        val stamped = fault.copy(
            id = nextFaultId.getAndIncrement(),
            timestampFormatted = KernelClockFormatter.format(fault.timestampMs)
        )
        faultLog.push(stamped)
        publishDiagnostics()
    }

    @Synchronized
    fun clearTransitions() {
        transitionLog.clear()
        publishDiagnostics()
    }

    @Synchronized
    fun clearFaults() {
        faultLog.clear()
        agents.values.forEach { it.clearFault() }
        publishDiagnostics()
    }

    @Synchronized
    fun currentTickCount(): Long = tickCount

    @Synchronized
    private fun publishDiagnostics() {
        val uptimeSec = ((System.currentTimeMillis() - startEpochMs) / 1000L).coerceAtLeast(0L)
        _diagnostics.value = KernelDiagnosticsSnapshot(
            tickCount = tickCount,
            tickIntervalMs = tickIntervalMs,
            isPaused = isPaused,
            uptimeSeconds = uptimeSec,
            totalBlackboardRevisions = blackboard.totalRevisions(),
            demoModeActive = demoModeFlag,
            agents = agents.values.map { it.toDiagnosticSnapshot() },
            blackboardEntries = blackboard.snapshotEntries(),
            recentTransitions = transitionLog.snapshot(),
            recentFaults = faultLog.snapshot()
        )
    }
}
