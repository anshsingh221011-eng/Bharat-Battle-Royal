#include "BharatBattleRoyale.h"

DEFINE_LOG_CATEGORY(LogBharat);
DEFINE_LOG_CATEGORY(LogBharatNet);
DEFINE_LOG_CATEGORY(LogBharatWorld);
DEFINE_LOG_CATEGORY(LogBharatUI);

void FBharatBattleRoyaleModule::StartupModule()
{
    UE_LOG(LogBharat, Log, TEXT("Bharat Battle Royale module initialized (UE 5.9)."));
}

void FBharatBattleRoyaleModule::ShutdownModule()
{
    UE_LOG(LogBharat, Log, TEXT("Bharat Battle Royale module shut down."));
}

IMPLEMENT_PRIMARY_GAME_MODULE(FBharatBattleRoyaleModule, BharatBattleRoyale, "BharatBattleRoyale");
