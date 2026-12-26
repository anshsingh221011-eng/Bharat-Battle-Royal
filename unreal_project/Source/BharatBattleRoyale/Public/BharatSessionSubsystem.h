#pragma once

#include "CoreMinimal.h"
#include "Subsystems/GameInstanceSubsystem.h"
#include "BharatSessionSubsystem.generated.h"

UENUM(BlueprintType)
enum class EBharatConnectionState : uint8
{
    Offline,
    Connecting,
    LobbySync,
    Connected,
    Reconnecting,
    Unavailable
};

UENUM(BlueprintType)
enum class EBharatMatchmakingState : uint8
{
    Idle,
    Searching,
    Unavailable
};

DECLARE_DYNAMIC_MULTICAST_DELEGATE_TwoParams(FOnBharatConnectionChanged, EBharatConnectionState, NewState, const FString&, StatusMessage);
DECLARE_DYNAMIC_MULTICAST_DELEGATE_TwoParams(FOnBharatMatchmakingChanged, EBharatMatchmakingState, NewState, const FString&, StatusMessage);

/**
 * Server-authoritative 50-player EOS exploration, login, party, lobby, matchmaking,
 * and reconnection foundation. Strictly honest: defaults to Offline and NEVER spawns
 * fake players, fake matches, or claims live connectivity without verified EOS config.
 */
UCLASS()
class BHARATBATTLEROYALE_API UBharatSessionSubsystem : public UGameInstanceSubsystem
{
    GENERATED_BODY()

public:
    UPROPERTY(BlueprintReadOnly, Category="Bharat|Network")
    int32 MaxPlayersTarget = 50;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Network")
    int32 ConnectedPlayersCount = 0;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Network")
    EBharatConnectionState ConnectionState = EBharatConnectionState::Offline;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Matchmaking")
    EBharatMatchmakingState MatchmakingState = EBharatMatchmakingState::Idle;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Auth")
    bool bIsEosLoggedIn = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Party")
    FString ActivePartyCode;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Network")
    FString LastStatusMessage = TEXT("Offline (Local Mode) — no EOS dedicated server configured.");

    UPROPERTY(BlueprintAssignable, Category="Bharat|Network")
    FOnBharatConnectionChanged OnConnectionStateChanged;

    UPROPERTY(BlueprintAssignable, Category="Bharat|Matchmaking")
    FOnBharatMatchmakingChanged OnMatchmakingStateChanged;

    UFUNCTION(BlueprintCallable, Category="Bharat|Auth")
    void RequestEosLogin();

    UFUNCTION(BlueprintCallable, Category="Bharat|Party")
    void CreateParty(const FString& PartyCode);

    UFUNCTION(BlueprintCallable, Category="Bharat|Party")
    void JoinPartyByCode(const FString& PartyCode);

    UFUNCTION(BlueprintCallable, Category="Bharat|Party")
    void LeaveParty();

    UFUNCTION(BlueprintCallable, Category="Bharat|Matchmaking")
    void StartMatchmaking(FName ModeId);

    UFUNCTION(BlueprintCallable, Category="Bharat|Matchmaking")
    void CancelMatchmaking();

    UFUNCTION(BlueprintCallable, Category="Bharat|Network")
    void RequestOnlineSession(const FString& DedicatedServerUrl);

    UFUNCTION(BlueprintCallable, Category="Bharat|Network")
    void AttemptReconnect();

    UFUNCTION(BlueprintCallable, Category="Bharat|Network")
    void DisconnectSession();

    UFUNCTION(BlueprintPure, Category="Bharat|Network")
    bool IsDedicatedServerConfigured() const { return !ConfiguredEndpoint.IsEmpty(); }

    UFUNCTION(BlueprintPure, Category="Bharat|Network")
    bool IsInParty() const { return !ActivePartyCode.IsEmpty(); }

    UFUNCTION(BlueprintPure, Category="Bharat|Network")
    FString GetConfiguredEndpoint() const { return ConfiguredEndpoint; }

    UFUNCTION(BlueprintPure, Category="Bharat|Network")
    int32 GetReconnectAttemptCount() const { return ReconnectAttempts; }

    UFUNCTION(BlueprintPure, Category="Bharat|Network")
    FString GetActiveOnlineSubsystemName() const;

private:
    FString ConfiguredEndpoint;
    int32 ReconnectAttempts = 0;
    static constexpr int32 MaxReconnectAttempts = 3;

    void TransitionState(EBharatConnectionState NewState, const FString& Message);
    void TransitionMatchmaking(EBharatMatchmakingState NewState, const FString& Message);
};
