# Fundamental-Distribute-RMI
COVID RMI notification system for distribute system

# CNDS team guide

## Compile and run (from `src`)
    javac -d out messages\*.java remote\*.java network\*.java covid\*.java ordering\*.java
    java -cp out network.Participant Alice <myIP> 2001
    java -cp out network.Participant Bob <myIP> 2001 <AliceIP> 2001
Add `gui\*.java` once the GUI exists. Console commands: list, check, send <text>, leave.

## Member 3 (causal ordering)
- Write `ordering/VectorClock.java` and `ordering/CausalOrderingHandler.java`, which implements `OrderingHandler`
  and takes a `Consumer<CovidMessage>` in its constructor, like `SimpleOrderingHandler`.
- Clock keys are peer IDs (`message.getSenderId()`), not names.
- `start(baseline)`: set your delivered counts to these values.
- Deliver a message from S when clock[S] == delivered[S] + 1, and clock[K] <= delivered[K]
  for every other peer K still in the group. A missing count is 0.
- Otherwise hold it. Re-check held messages after every delivery and after `peerLeft`.
- Replace `SimpleOrderingHandler` in `Participant.main` (and in the GUI).

## Member 4 (GUI and integration)
    Participant me = new Participant(name,
            new SimpleOrderingHandler(msg -> SwingUtilities.invokeLater(() -> showMessage(msg))));
    me.setPeerListener(() -> SwingUtilities.invokeLater(() -> showPeers(me.getPeerNames())));
    me.createGroup(myIP, port);                      // first participant
    me.join(myIP, port, contactIP, contactPort);     // everyone else
    showPeers(me.getPeerNames());                    // fill the list after creating or joining

    InfectionDetector detector = new InfectionDetector();   // one per join
    InfectionDetector.Result result = detector.checkAndNotify(me);
    showResult(result.report);

    me.leave();
- `createGroup`, `join` and `checkAndNotify` use the network: call them from a `SwingWorker`, not the UI thread.
- Always use `invokeLater` (never `invokeAndWait`) in the two callbacks above.
- Disable the Leave button when `me.isFounder()` is true.
- Call `leave()` when a non-founder closes the window.
- Show the exception message when joining fails (for example, name already taken).
