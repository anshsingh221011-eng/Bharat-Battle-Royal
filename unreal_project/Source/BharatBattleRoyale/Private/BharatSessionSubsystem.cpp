#include "BharatSessionSubsystem.h"
#include "BharatBattleRoyale.h"
#include "OnlineSubsystem.h"

FString UBharatSessionSubsystem::GetActiveOnlineSubsystemName() const
{
    if (IOnlineSubsystem* OSS = IOnlineSubsystem::Get())
    {
        return OSS->GetSubsystemName().ToString();
    }
    return TEXT("NONE");
}

void UBharatSessionSubsystem::RequestEosLogin()
{
    const FString OSSName = GetActiveOnlineSubsystemName();
    bIsEosLoggedIn = false;
    if (OSSName != TEXT("EOS"))
    {
        TransitionState(EBharatConnectionState::Unavailable,
            FString::Printf(TEXT("EOS login unavailable (active OSS=%s). Offline training remains enabled."), *OSSName));
        return;
    }
    TransitionState(EBharatConnectionState::Connecting,
        TEXT("EOS OSS active — live Connect login requires Epic Developer Portal credentials injected at launch."));
}

void UBharatSessionSubsystem::CreateParty(const FString& PartyCode)
{
    const FString Clean = PartyCode.TrimStartAndEnd().ToUpper();
    if (Clean.IsEmpty())
    {
        TransitionState(EBharatConnectionState::Unavailable, TEXT("Cannot create party: party code is empty."));
        return;
    }
    ActivePartyCode = Clean;
    TransitionState(ConnectionState == EBharatConnectionState::Offline ? EBharatConnectionState::Offline : EBharatConnectionState::LobbySync,
        FString::Printf(TEXT("Local party code prepared: %s (requires live EOS backend to invite remote players)."), *ActivePartyCode));
}

void UBharatSessionSubsystem::JoinPartyByCode(const FString& PartyCode)
{
    const FString Clean = PartyCode.TrimStartAndEnd().ToUpper();
    if (Clean.IsEmpty())
    {
        TransitionState(EBharatConnectionState::Unavailable, TEXT("Cannot join party: enter a valid party code."));
        return;
    }
    if (!IsDedicatedServerConfigured())
    {
        TransitionState(EBharatConnectionState::Unavailable,
            TEXT("Remote party join unavailable without configured EOS dedicated server/credentials."));
        return;
    }
    ActivePartyCode = Clean;
    TransitionState(EBharatConnectionState::LobbySync,
        FString::Printf(TEXT("Requested join for party %s — awaiting EOS lobby sync."), *ActivePartyCode));
}

void UBharatSessionSubsystem::LeaveParty()
{
    ActivePartyCode.Empty();
    TransitionState(ConnectionState, TEXT("Left party."));
}

void UBharatSessionSubsystem::StartMatchmaking(FName ModeId)
{
    if (!IsDedicatedServerConfigured())
    {
        TransitionMatchmaking(EBharatMatchmakingState::Unavailable,
            FString::Printf(TEXT("Matchmaking unavailable for mode %s — no EOS dedicated server configured. Offline training works locally."), *ModeId.ToString()));
        return;
    }
    TransitionMatchmaking(EBharatMatchmakingState::Searching,
        FString::Printf(TEXT("Queued for mode %s via %s (awaiting real server ticket)."), *ModeId.ToString(), *ConfiguredEndpoint));
}

void UBharatSessionSubsystem::CancelMatchmaking()
{
    TransitionMatchmaking(EBharatMatchmakingState::Idle, TEXT("Matchmaking cancelled."));
}

void UBharatSessionSubsystem::RequestOnlineSession(const FString& DedicatedServerUrl)
{
    const FString Trimmed = DedicatedServerUrl.TrimStartAndEnd();
    if (Trimmed.IsEmpty())
    {
        ConfiguredEndpoint.Empty();
        ConnectedPlayersCount = 0;
        ReconnectAttempts = 0;
        TransitionState(EBharatConnectionState::Unavailable,
            TEXT("No dedicated EOS server URL configured. Local training and exploration remain available."));
        return;
    }

    ConfiguredEndpoint = Trimmed;
    ReconnectAttempts = 0;
    const FString OSSName = GetActiveOnlineSubsystemName();
    TransitionState(EBharatConnectionState::Connecting,
        FString::Printf(TEXT("Configured endpoint %s (OSS=%s) — requires live EOS credentials and dedicated server verification."), *ConfiguredEndpoint, *OSSName));
    UE_LOG(LogBharatNet, Log, TEXT("Session requested for endpoint: %s (OSS=%s, target max=%d)"),
        *ConfiguredEndpoint, *OSSName, MaxPlayersTarget);
}

void UBharatSessionSubsystem::AttemptReconnect()
{
    if (ConfiguredEndpoint.IsEmpty())
    {
        TransitionState(EBharatConnectionState::Unavailable, TEXT("Cannot reconnect: no server endpoint configured."));
        return;
    }
    if (ReconnectAttempts >= MaxReconnectAttempts)
    {
        TransitionState(EBharatConnectionState::Offline, TEXT("Reconnection limit reached. Returned to Offline mode."));
        return;
    }
    ReconnectAttempts++;
    TransitionState(EBharatConnectionState::Reconnecting,
        FString::Printf(TEXT("Reconnect attempt %d/%d to %s"), ReconnectAttempts, MaxReconnectAttempts, *ConfiguredEndpoint));
}

void UBharatSessionSubsystem::DisconnectSession()
{
    ConnectedPlayersCount = 0;
    ReconnectAttempts = 0;
    ActivePartyCode.Empty();
    bIsEosLoggedIn = false;
    TransitionMatchmaking(EBharatMatchmakingState::Idle, TEXT("Idle"));
    TransitionState(EBharatConnectionState::Offline, TEXT("Disconnected cleanly to Offline (Local Mode)."));
}

void UBharatSessionSubsystem::TransitionState(EBharatConnectionState NewState, const FString& Message)
{
    ConnectionState = NewState;
    LastStatusMessage = Message;
    OnConnectionStateChanged.Broadcast(NewState, Message);
}

void UBharatSessionSubsystem::TransitionMatchmaking(EBharatMatchmakingState NewState, const FString& Message)
{
    MatchmakingState = NewState;
    LastStatusMessage = Message;
    OnMatchmakingStateChanged.Broadcast(NewState, Message);
}
