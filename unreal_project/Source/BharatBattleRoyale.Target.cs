using UnrealBuildTool;
using System.Collections.Generic;

public class BharatBattleRoyaleTarget : TargetRules
{
    public BharatBattleRoyaleTarget(TargetInfo Target) : base(Target)
    {
        Type = TargetType.Game;
        DefaultBuildSettings = BuildSettingsVersion.Latest;
        IncludeOrderVersion = EngineIncludeOrderVersion.Latest;
        ExtraModuleNames.Add("BharatBattleRoyale");
    }
}
