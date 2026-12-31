import { useState } from "react";
import {
  startNativeCall,
  stopNativeCall,
  setNativeMuted,
  setNativeLowPowerMode,
  type AudioFxStatus,
} from "./bridge/nativeBridge";

export function useBridgeNetCall() {
  const [fxStatus, setFxStatus] = useState<AudioFxStatus>({
    aecEnabled: false,
    nsEnabled: false,
  });
  const [lowPowerMode, setLowPowerMode] = useState(true);
  const [muted, setMuted] = useState(false);

  const handleStartCall = (peerIp: string) => {
    const status = startNativeCall({
      peerIp,
      port: 50005,
      lowBitrateMode: lowPowerMode,
    });
    setFxStatus(status);
  };

  const handleEndCall = () => {
    stopNativeCall();
    setMuted(false);
  };

  const handleToggleMute = () => {
    const next = !muted;
    setMuted(next);
    setNativeMuted(next);
  };

  const handleToggleLowPower = () => {
    const next = !lowPowerMode;
    setLowPowerMode(next);
    setNativeLowPowerMode(next);
  };

  return {
    fxStatus,
    lowPowerMode,
    muted,
    handleStartCall,
    handleEndCall,
    handleToggleMute,
    handleToggleLowPower,
  };
}
