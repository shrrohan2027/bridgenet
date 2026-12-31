export interface AudioFxStatus {
  aecEnabled: boolean;
  nsEnabled: boolean;
}

export interface NativeVoiceParams {
  peerIp: string;
  port?: number;
  lowBitrateMode: boolean;
}

export interface BridgeNetNativeInterface {
  startCall?: (params: NativeVoiceParams) => string; // JSON string: AudioFxStatus
  stopCall?: () => void;
  setMuted?: (muted: boolean) => void;
  setLowPowerMode?: (enabled: boolean) => void;
}

declare global {
  interface Window {
    BridgeNetNative?: BridgeNetNativeInterface;
  }
}

export function startNativeCall(params: NativeVoiceParams): AudioFxStatus {
  const nativeBridge = window.BridgeNetNative;
  if (!nativeBridge?.startCall) {
    // Web / Muse AI preview fallback
    return { aecEnabled: false, nsEnabled: false };
  }

  try {
    // Android @JavascriptInterface only accepts primitive/String args, so the
    // params object is sent as a JSON string; Kotlin parses peerIp/port/lowBitrate.
    const raw = (nativeBridge.startCall as unknown as (json: string) => string)(
      JSON.stringify({
        peerIp: params.peerIp || "192.168.49.1",
        port: params.port ?? 50005,
        lowBitrate: params.lowBitrateMode,
        lowBitrateMode: params.lowBitrateMode,
      }),
    );
    const parsed = JSON.parse(raw) as Partial<AudioFxStatus>;
    return {
      aecEnabled: Boolean(parsed.aecEnabled),
      nsEnabled: Boolean(parsed.nsEnabled),
    };
  } catch {
    return { aecEnabled: false, nsEnabled: false };
  }
}

export function stopNativeCall(): void {
  window.BridgeNetNative?.stopCall?.();
}

export function setNativeMuted(muted: boolean): void {
  window.BridgeNetNative?.setMuted?.(muted);
}

export function setNativeLowPowerMode(enabled: boolean): void {
  window.BridgeNetNative?.setLowPowerMode?.(enabled);
}
