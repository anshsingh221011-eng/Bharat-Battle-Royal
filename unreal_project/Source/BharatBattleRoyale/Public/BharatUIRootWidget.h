#pragma once

#include "CoreMinimal.h"
#include "CommonActivatableWidget.h"
#include "BharatTypes.h"
#include "BharatUIRootWidget.generated.h"

DECLARE_DYNAMIC_MULTICAST_DELEGATE_OneParam(FOnBharatScreenChanged, EBharatScreenId, ActiveScreen);

/**
 * CommonUI root navigation controller coordinating all 14 screens:
 * Splash, MainLobby, PlayerProfile, CharacterPreview, Customization,
 * ModeSelection, Party, Friends, Training, Settings, Loading, Pause,
 * MatchResults, MapOverview.
 */
UCLASS(Abstract, Blueprintable)
class BHARATBATTLEROYALE_API UBharatUIRootWidget : public UCommonActivatableWidget
{
    GENERATED_BODY()

public:
    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void SetActiveScreen(EBharatScreenId NewScreen, bool bPushToStack = true);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    bool NavigateBack();

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionStartTraining();

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionRestartTraining();

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionStartExploration(EBharatDistrictId DistrictId);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionStartAerialEntry(const FVector& AircraftStartLocation);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSaveCustomization(const FString& Callsign, FName OutfitId, FName HeadgearId, FLinearColor AccentColor);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSaveFavoriteEmote(FName EmoteId);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionApplyGraphicsPreset(EBharatGraphicsTier Tier);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSaveControlSettings(float Sensitivity, bool bInvertY, EBharatTouchLayoutPreset LayoutPreset);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSaveLanguage(const FString& LanguageCode);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSetNpcCrowdDensity(int32 DensityLevel);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSetWorldPreferences(float TimeOfDayHours, EBharatWeatherType WeatherType);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionSaveAudioMix(float Master, float Sfx, float Ambient, float Music, bool bMuted);

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void ActionProbeServer(const FString& EndpointUrl);

    UFUNCTION(BlueprintPure, Category="Bharat|UI")
    EBharatScreenId GetCurrentScreen() const { return CurrentScreen; }

    UPROPERTY(BlueprintAssignable, Category="Bharat|UI")
    FOnBharatScreenChanged OnScreenChanged;

protected:
    UPROPERTY(BlueprintReadOnly, Category="Bharat|UI")
    EBharatScreenId CurrentScreen = EBharatScreenId::Splash;

    UPROPERTY()
    TArray<EBharatScreenId> NavigationStack;

    UFUNCTION(BlueprintImplementableEvent, Category="Bharat|UI")
    void BP_OnScreenChanged(EBharatScreenId NewScreen);
};
