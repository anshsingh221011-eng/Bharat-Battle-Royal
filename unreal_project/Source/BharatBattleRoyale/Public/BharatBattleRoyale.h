#pragma once

#include "CoreMinimal.h"
#include "Modules/ModuleManager.h"

DECLARE_LOG_CATEGORY_EXTERN(LogBharat, Log, All);
DECLARE_LOG_CATEGORY_EXTERN(LogBharatNet, Log, All);
DECLARE_LOG_CATEGORY_EXTERN(LogBharatWorld, Log, All);
DECLARE_LOG_CATEGORY_EXTERN(LogBharatUI, Log, All);

class FBharatBattleRoyaleModule : public FDefaultGameModuleImpl
{
public:
    virtual void StartupModule() override;
    virtual void ShutdownModule() override;
};
