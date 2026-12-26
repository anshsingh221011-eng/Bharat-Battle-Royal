#include "BharatUIRootWidget.h"
#include "BharatAtmosphereManager.h"
#include "BharatAudioSubsystem.h"
#include "BharatCharacter.h"
#include "BharatGameInstance.h"
#include "BharatSaveGame.h"
#include "BharatSessionSubsystem.h"
#include "BharatSettingsSubsystem.h"
#include "BharatTrainingCourse.h"
#include "Engine/World.h"
#include "Kismet/GameplayStatics.h"

void UBharatUIRootWidget::SetActiveScreen(EBharatScreenId NewScreen, bool bPushToStack)
{
    if (bPushToStack && CurrentScreen != NewScreen)
    {
        if (NavigationStack.Num() == 0 || NavigationStack.Last() != CurrentScreen)
        {
            NavigationStack.Add(CurrentScreen);
        }
    }
    CurrentScreen = NewScreen;
    BP_OnScreenChanged(NewScreen);
    OnScreenChanged.Broadcast(NewScreen);
}

bool UBharatUIRootWidget::NavigateBack()
{
    if (NavigationStack.Num() == 0)
    {
        return false;
    }
    const EBharatScreenId Previous = NavigationStack.Pop();
    CurrentScreen = Previous;
    BP_OnScreenChanged(Previous);
    OnScreenChanged.Broadcast(Previous);
    return true;
}

void UBharatUIRootWidget::ActionStartTraining()
{
    SetActiveScreen(EBharatScreenId::Loading, false);
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        GI->TravelToMapWithLoading(TEXT("L_TrainingArena"), EBharatDistrictId::TrainingArena);
    }
}

void UBharatUIRootWidget::ActionRestartTraining()
{
    if (UWorld* World = GetWorld())
    {
        TArray<AActor*> Managers;
        UGameplayStatics::GetAllActorsOfClass(World, ABharatTrainingCourseManager::StaticClass(), Managers);
        for (AActor* Actor : Managers)
        {
            if (ABharatTrainingCourseManager* Mgr = Cast<ABharatTrainingCourseManager>(Actor))
            {
                Mgr->ResetCourse();
            }
        }
    }
    SetActiveScreen(EBharatScreenId::Training, false);
}

void UBharatUIRootWidget::ActionStartExploration(EBharatDistrictId DistrictId)
{
    SetActiveScreen(EBharatScreenId::Loading, false);
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        GI->TravelToMapWithLoading(TEXT("L_BharatOpenWorld"), DistrictId);
    }
}

void UBharatUIRootWidget::ActionSaveCustomization(const FString& Callsign, FName OutfitId, FName HeadgearId, FLinearColor AccentColor)
{
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->Callsign = Callsign.Left(16);
            Save->EquippedOutfitId = OutfitId;
            Save->EquippedHeadgearId = HeadgearId;
            Save->AccentColor = AccentColor;
            GI->PersistSave();
        }
    }
    if (ABharatCharacter* Char = Cast<ABharatCharacter>(UGameplayStatics::GetPlayerPawn(GetWorld(), 0)))
    {
        Char->ApplyCustomization(OutfitId, HeadgearId, AccentColor);
    }
}

void UBharatUIRootWidget::ActionSaveFavoriteEmote(FName EmoteId)
{
    if (EmoteId.IsNone()) return;
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->FavoriteEmoteId = EmoteId;
            GI->PersistSave();
        }
    }
    if (ABharatCharacter* Char = Cast<ABharatCharacter>(UGameplayStatics::GetPlayerPawn(GetWorld(), 0)))
    {
        Char->SetFavoriteEmote(EmoteId);
    }
}

void UBharatUIRootWidget::ActionApplyGraphicsPreset(EBharatGraphicsTier Tier)
{
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSettingsSubsystem* Settings = GI->GetSubsystem<UBharatSettingsSubsystem>())
        {
            Settings->ApplyGraphicsTier(Tier, GI->GetSaveData());
            GI->PersistSave();
        }
    }
}

void UBharatUIRootWidget::ActionSaveControlSettings(float Sensitivity, bool bInvertY, EBharatTouchLayoutPreset LayoutPreset)
{
    const float ClampedSens = FMath::Clamp(Sensitivity, 0.3f, 2.5f);
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->CameraSensitivity = ClampedSens;
            Save->bInvertLookY = bInvertY;
            Save->TouchLayoutPreset = LayoutPreset;
            GI->PersistSave();
        }
    }
    if (ABharatCharacter* Char = Cast<ABharatCharacter>(UGameplayStatics::GetPlayerPawn(GetWorld(), 0)))
    {
        Char->SetCameraPreferences(ClampedSens, bInvertY);
    }
}

void UBharatUIRootWidget::ActionSetWorldPreferences(float TimeOfDayHours, EBharatWeatherType WeatherType)
{
    const float ClampedHour = FMath::Fmod(TimeOfDayHours + 24.f, 24.f);
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->TimeOfDayHours = ClampedHour;
            Save->WeatherType = WeatherType;
            GI->PersistSave();
        }
    }
    if (UWorld* World = GetWorld())
    {
        TArray<AActor*> Managers;
        UGameplayStatics::GetAllActorsOfClass(World, ABharatAtmosphereManager::StaticClass(), Managers);
        for (AActor* Actor : Managers)
        {
            if (ABharatAtmosphereManager* Atm = Cast<ABharatAtmosphereManager>(Actor))
            {
                Atm->SetTimeOfDayHours(ClampedHour);
                Atm->SetWeatherType(WeatherType);
            }
        }
    }
}

void UBharatUIRootWidget::ActionSaveAudioMix(float Master, float Sfx, float Ambient, float Music, bool bMuted)
{
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->MasterVolume = FMath::Clamp(Master, 0.f, 1.f);
            Save->SfxVolume = FMath::Clamp(Sfx, 0.f, 1.f);
            Save->AmbientVolume = FMath::Clamp(Ambient, 0.f, 1.f);
            Save->MusicVolume = FMath::Clamp(Music, 0.f, 1.f);
            Save->bAudioMuted = bMuted;
            GI->PersistSave();
        }
        if (UBharatAudioSubsystem* Audio = GI->GetSubsystem<UBharatAudioSubsystem>())
        {
            Audio->ApplyAudioMix(Master, Sfx, Ambient, Music, bMuted);
        }
    }
}

void UBharatUIRootWidget::ActionStartAerialEntry(const FVector& AircraftStartLocation)
{
    if (ABharatCharacter* Char = Cast<ABharatCharacter>(UGameplayStatics::GetPlayerPawn(GetWorld(), 0)))
    {
        Char->EnterAerialEntry(AircraftStartLocation);
    }
}

void UBharatUIRootWidget::ActionSaveLanguage(const FString& LanguageCode)
{
    const FString CleanCode = LanguageCode.TrimStartAndEnd().Left(8).ToLower();
    if (CleanCode.IsEmpty())
    {
        return;
    }
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->LanguageCode = CleanCode;
            GI->PersistSave();
        }
    }
}

void UBharatUIRootWidget::ActionSetNpcCrowdDensity(int32 DensityLevel)
{
    const int32 Clamped = FMath::Clamp(DensityLevel, 0, 3);
    if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (UBharatSaveGame* Save = GI->GetSaveData())
        {
            Save->NpcCrowdDensity = Clamped;
            GI->PersistSave();
        }
    }
}

void UBharatUIRootWidget::ActionProbeServer(const FString& EndpointUrl)
{
    if (UGameInstance* GI = GetGameInstance())
    {
        if (UBharatSessionSubsystem* Session = GI->GetSubsystem<UBharatSessionSubsystem>())
        {
            Session->RequestOnlineSession(EndpointUrl);
        }
    }
}
