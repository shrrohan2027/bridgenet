import { useState } from "react";
import BridgeNet from "./components/BridgeNet";
import { useBridgeNetCall } from "./useBridgeNetCall";

export default function App() {
  const { lowPowerMode, handleStartCall, handleEndCall } = useBridgeNetCall();
  const [inCall, setInCall] = useState(false);

  return (
    <BridgeNet
      callState={inCall ? "connected" : "idle"}
      lowPowerMode={lowPowerMode}
      batterySaverMode={lowPowerMode}
      onCall={() => {
        handleStartCall("192.168.49.1");
        setInCall(true);
      }}
      onEnd={() => {
        handleEndCall();
        setInCall(false);
      }}
    />
  );
}
