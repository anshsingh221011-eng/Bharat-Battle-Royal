#include "BharatGameInstance.h"
#include "BharatBattleRoyale.h"
#include "BharatSaveGame.h"
#include "BharatSettingsSubsystem.h"
#include "Kismet/GameplayStatics.h"

void UBharatGameInstance::Init()
{
    Super::Init();
    LoadOrCreateSave();

    if (UBharatSettingsSubsystem* Settings = GetSubsystem<UBharatSettingsSubsystem>())
    {
        Settings->AutoDetectRecommendedProfile();
        Settings->ApplySavedSettings(CachedSaveGame);
    }
    UE_LOG(LogBharat, Log, TEXT("BharatGameInstance initialized."));
}

void UBharatGameInstance::LoadOrCreateSave()
{
    const FString Slot = GetSaveSlotName();
    if (UGameplayStatics::DoesSaveGameExist(Slot, 0))
    {
        CachedSaveGame = Cast<UBharatSaveGame>(UGameplayStatics::LoadGameFromSlot(Slot, 0));
    }
    if (!CachedSaveGame)
    {
        CachedSaveGame = Cast<UBharatSaveGame>(UGameplayStatics::CreateSaveGameObject(UBharatSaveGame::StaticClass()));
        PersistSave();
    }
}

bool UBharatGameInstance::PersistSave()
{
    if (!CachedSaveGame) return false;
    return UGameplayStatics::SaveGameToSlot(CachedSaveGame, GetSaveSlotName(), 0);
}

void UBharatGameInstance::TravelToMapWithLoading(FName MapPackageName, EBharatDistrictId TargetDistrict)
{
    PendingDistrict = TargetDistrict;
    UE_LOG(LogBharat, Log, TEXT("Travelling to map %s (District=%d)"), *MapPackageName.ToString(), static_cast<int32>(TargetDistrict));
    UGameplayStatics::OpenLevel(this, MapPackageName);
}
