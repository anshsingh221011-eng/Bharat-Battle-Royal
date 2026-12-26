#if WITH_DEV_AUTOMATION_TESTS

#include "BharatAircraft.h"
#include "BharatAudioSubsystem.h"
#include "BharatCharacter.h"
#include "BharatDataAssets.h"
#include "BharatModularBuilding.h"
#include "BharatSaveGame.h"
#include "BharatSessionSubsystem.h"
#include "BharatSettingsSubsystem.h"
#include "BharatTrainingCourse.h"
#include "BharatTypes.h"
#include "Misc/AutomationTest.h"

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatSessionOfflineTest,
    "Bharat.Session.DefaultsToOffline",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatSessionOfflineTest::RunTest(const FString& Parameters)
{
    UBharatSessionSubsystem* Session = NewObject<UBharatSessionSubsystem>();
    TestEqual(TEXT("Default state must be Offline"), Session->ConnectionState, EBharatConnectionState::Offline);
    TestFalse(TEXT("No server should be configured by default"), Session->IsDedicatedServerConfigured());
    TestEqual(TEXT("Connected players must be 0 offline"), Session->ConnectedPlayersCount, 0);
    TestEqual(TEXT("Target max players must be 50"), Session->MaxPlayersTarget, 50);

    Session->RequestOnlineSession(TEXT(""));
    TestEqual(TEXT("Empty URL reports Unavailable"), Session->ConnectionState, EBharatConnectionState::Unavailable);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatSaveDefaultsTest,
    "Bharat.SaveGame.DefaultsAreValid",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatSaveDefaultsTest::RunTest(const FString& Parameters)
{
    UBharatSaveGame* Save = NewObject<UBharatSaveGame>();
    TestTrue(TEXT("Callsign not empty"), !Save->Callsign.IsEmpty());
    TestTrue(TEXT("Resolution scale bounded"), Save->ResolutionScale >= 0.55f && Save->ResolutionScale <= 1.0f);
    TestTrue(TEXT("FPS cap valid"), Save->TargetFrameRate >= 30 && Save->TargetFrameRate <= 120);
    TestFalse(TEXT("Favorite emote initialized"), Save->FavoriteEmoteId.IsNone());
    TestEqual(TEXT("Default language is en"), Save->LanguageCode, FString(TEXT("en")));
    TestTrue(TEXT("NPC crowd density bounded 0..3"), Save->NpcCrowdDensity >= 0 && Save->NpcCrowdDensity <= 3);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatAudioMuteTest,
    "Bharat.Audio.MuteReturnsZero",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatAudioMuteTest::RunTest(const FString& Parameters)
{
    UBharatAudioSubsystem* Audio = NewObject<UBharatAudioSubsystem>();
    Audio->ApplyAudioMix(1.0f, 1.0f, 1.0f, 1.0f, true);
    TestEqual(TEXT("Muted effective volume must be 0"), Audio->GetEffectiveVolume(1.0f), 0.f);
    Audio->ApplyAudioMix(0.8f, 0.5f, 0.5f, 0.5f, false);
    TestTrue(TEXT("Unmuted effective volume positive"), Audio->GetEffectiveVolume(0.5f) > 0.f);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatTrainingOrderTest,
    "Bharat.Training.CheckpointProgression",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatTrainingOrderTest::RunTest(const FString& Parameters)
{
    ABharatTrainingCourseManager* Mgr = NewObject<ABharatTrainingCourseManager>();
    Mgr->StartCourse(TEXT("FullParkour"), 3);
    Mgr->RegisterCheckpointHit(2, TEXT("FullParkour")); // out of order -> ignored
    TestEqual(TEXT("Out-of-order hit ignored"), Mgr->GetActiveCheckpointIndex(), 0);
    Mgr->RegisterCheckpointHit(0, TEXT("WrongCourse")); // wrong course -> ignored
    TestEqual(TEXT("Wrong-course hit ignored"), Mgr->GetActiveCheckpointIndex(), 0);
    Mgr->RegisterCheckpointHit(0, TEXT("FullParkour"));
    Mgr->RegisterCheckpointHit(1, TEXT("FullParkour"));
    Mgr->RegisterCheckpointHit(2, TEXT("FullParkour"));
    TestTrue(TEXT("Course marked completed"), Mgr->IsCourseCompleted());

    Mgr->ResetCourse();
    TestEqual(TEXT("Reset restores checkpoint index 0"), Mgr->GetActiveCheckpointIndex(), 0);
    TestFalse(TEXT("Reset clears completed flag"), Mgr->IsCourseCompleted());
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatTrainingMedalTest,
    "Bharat.Training.MedalCalculation",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatTrainingMedalTest::RunTest(const FString& Parameters)
{
    TestEqual(TEXT("<= par earns Gold"), ABharatTrainingCourseManager::ComputeTrainingMedal(28.f, 30.f), EBharatTrainingMedal::Gold);
    TestEqual(TEXT("<= 1.25x par earns Silver"), ABharatTrainingCourseManager::ComputeTrainingMedal(35.f, 30.f), EBharatTrainingMedal::Silver);
    TestEqual(TEXT("<= 1.60x par earns Bronze"), ABharatTrainingCourseManager::ComputeTrainingMedal(45.f, 30.f), EBharatTrainingMedal::Bronze);
    TestEqual(TEXT("> 1.60x par earns Finisher"), ABharatTrainingCourseManager::ComputeTrainingMedal(60.f, 30.f), EBharatTrainingMedal::Finisher);
    TestEqual(TEXT("0s returns Finisher"), ABharatTrainingCourseManager::ComputeTrainingMedal(0.f, 30.f), EBharatTrainingMedal::Finisher);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatScreenCountTest,
    "Bharat.UI.HasFourteenScreens",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatScreenCountTest::RunTest(const FString& Parameters)
{
    const int32 LastScreenVal = static_cast<int32>(EBharatScreenId::MapOverview);
    TestEqual(TEXT("EBharatScreenId must contain exactly 14 screens (0..13)"), LastScreenVal + 1, 14);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatGraphicsTierCapsTest,
    "Bharat.Settings.GraphicsTierFpsCaps",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatGraphicsTierCapsTest::RunTest(const FString& Parameters)
{
    UBharatSettingsSubsystem* Settings = NewObject<UBharatSettingsSubsystem>();
    UBharatSaveGame* Save = NewObject<UBharatSaveGame>();
    Settings->ApplyGraphicsTier(EBharatGraphicsTier::Low, Save);
    TestEqual(TEXT("Low tier targets 30 FPS"), Save->TargetFrameRate, 30);
    Settings->ApplyGraphicsTier(EBharatGraphicsTier::Medium, Save);
    TestEqual(TEXT("Medium tier targets 60 FPS"), Save->TargetFrameRate, 60);
    Settings->ApplyGraphicsTier(EBharatGraphicsTier::High, Save);
    TestEqual(TEXT("High tier targets 90 FPS"), Save->TargetFrameRate, 90);
    Settings->ApplyGraphicsTier(EBharatGraphicsTier::Ultra, Save);
    TestEqual(TEXT("Ultra tier targets 120 FPS"), Save->TargetFrameRate, 120);
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatCharacterDefaultsTest,
    "Bharat.Character.CustomizationAndStateDefaults",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatCharacterDefaultsTest::RunTest(const FString& Parameters)
{
    ABharatCharacter* Char = NewObject<ABharatCharacter>();
    TestEqual(TEXT("Default MoveState is Idle"), Char->GetMoveState(), EBharatMoveState::Idle);
    TestEqual(TEXT("Default Stamina is 1.0"), Char->GetStaminaNormalized(), 1.0f);
    TestTrue(TEXT("WorldMinSafeZ rescue threshold is below ground"), Char->GetWorldMinSafeZ() <= -1000.f);
    TestTrue(TEXT("CameraBoom probe size prevents thin-wall peeking"), Char->GetCameraProbeSize() >= 16.f);
    TestFalse(TEXT("Not in aircraft entry by default"), Char->IsInAircraftEntry());
    TestFalse(TEXT("Not skydiving by default"), Char->IsSkydiving());
    TestFalse(TEXT("Not parachuting by default"), Char->IsParachuting());
    Char->SetFavoriteEmote(TEXT("Victory"));
    TestEqual(TEXT("Favorite emote updates"), Char->GetFavoriteEmoteId(), FName(TEXT("Victory")));
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatBuildingSafetyTest,
    "Bharat.World.ModularBuildingSafeRebuildAndDoor",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatBuildingSafetyTest::RunTest(const FString& Parameters)
{
    ABharatModularBuilding* Bldg = NewObject<ABharatModularBuilding>();
    Bldg->RebuildBuildingAndInterior(); // No DataTable assigned -> must safely return 0 spawned furniture.
    TestEqual(TEXT("Safe rebuild without DataTable leaves 0 furniture"), Bldg->GetSpawnedFurnitureCount(), 0);
    TestFalse(TEXT("Door defaults to closed"), Bldg->IsDoorOpen());
    Bldg->ToggleDoor();
    TestTrue(TEXT("ToggleDoor opens door"), Bldg->IsDoorOpen());
    Bldg->ToggleDoor();
    TestFalse(TEXT("Second ToggleDoor closes door"), Bldg->IsDoorOpen());
    TArray<FString> Issues;
    TestTrue(TEXT("Empty mesh building has no missing UBodySetup issues"), Bldg->ValidateBuildingCollision(Issues));
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatAircraftCorridorTest,
    "Bharat.World.AircraftCorridorDropWindow",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatAircraftCorridorTest::RunTest(const FString& Parameters)
{
    ABharatAircraftCarrier* Carrier = NewObject<ABharatAircraftCarrier>();
    TestFalse(TEXT("Flight inactive by default"), Carrier->IsFlightActive());
    TestFalse(TEXT("Drop window closed before launch"), Carrier->IsDropWindowOpen());
    Carrier->StartFlightCorridor(FVector(0.f, 0.f, 38000.f), FVector(10000.f, 0.f, 38000.f), 40.f);
    TestTrue(TEXT("Flight becomes active on launch"), Carrier->IsFlightActive());
    TestEqual(TEXT("Flight progress starts at 0"), Carrier->GetFlightProgress(), 0.f);
    TestFalse(TEXT("Drop window closed at progress 0"), Carrier->IsDropWindowOpen());
    Carrier->Tick(10.f); // progress = 0.25 -> inside [0.15, 0.92]
    TestTrue(TEXT("Drop window opens inside corridor band"), Carrier->IsDropWindowOpen());
    Carrier->Tick(35.f); // progress reaches 1.0 -> flight finishes
    TestFalse(TEXT("Flight completes at progress 1.0"), Carrier->IsFlightActive());
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatDataAssetsDefaultsTest,
    "Bharat.DataAssets.DefaultsValid",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatDataAssetsDefaultsTest::RunTest(const FString& Parameters)
{
    UBharatCharacterConfigDataAsset* CharCfg = NewObject<UBharatCharacterConfigDataAsset>();
    TestTrue(TEXT("SprintSpeed exceeds RunSpeed"), CharCfg->SprintSpeed > CharCfg->RunSpeed);
    TestTrue(TEXT("CameraProbeSize >= 16cm"), CharCfg->CameraProbeSize >= 16.f);
    TestTrue(TEXT("WorldMinSafeZ below ground"), CharCfg->WorldMinSafeZ <= -1000.f);

    UBharatDistrictDataAsset* District = NewObject<UBharatDistrictDataAsset>();
    TestTrue(TEXT("District radius positive"), District->RadiusCm > 0.f);

    UBharatCosmeticDataAsset* Cosmetic = NewObject<UBharatCosmeticDataAsset>();
    TestFalse(TEXT("Default cosmetic slot set"), Cosmetic->SlotType.IsNone());
    return true;
}

IMPLEMENT_SIMPLE_AUTOMATION_TEST(FBharatSessionEosHonestyTest,
    "Bharat.Session.EosMatchmakingAndPartyHonesty",
    EAutomationTestFlags_ApplicationContextMask | EAutomationTestFlags::ProductFilter)

bool FBharatSessionEosHonestyTest::RunTest(const FString& Parameters)
{
    UBharatSessionSubsystem* Session = NewObject<UBharatSessionSubsystem>();
    Session->StartMatchmaking(TEXT("Explore"));
    TestEqual(TEXT("Matchmaking reports Unavailable without server"), Session->MatchmakingState, EBharatMatchmakingState::Unavailable);
    TestFalse(TEXT("Not logged into EOS by default"), Session->bIsEosLoggedIn);
    Session->CreateParty(TEXT("IND123"));
    TestTrue(TEXT("Local party code prepared"), Session->IsInParty());
    Session->JoinPartyByCode(TEXT("REMOTE9"));
    TestEqual(TEXT("Remote party join rejected without server"), Session->ConnectionState, EBharatConnectionState::Unavailable);
    Session->LeaveParty();
    TestFalse(TEXT("Party cleared on LeaveParty"), Session->IsInParty());
    return true;
}

#endif
