using UnrealBuildTool;
using System.Collections.Generic;

public class BharatBattleRoyaleEditorTarget : TargetRules
{
    public BharatBattleRoyaleEditorTarget(TargetInfo Target) : base(Target)
    {
        Type = TargetType.Editor;
        DefaultBuildSettings = BuildSettingsVersion.Latest;
        IncludeOrderVersion = EngineIncludeOrderVersion.Latest;
        ExtraModuleNames.Add("BharatBattleRoyale");
    }
}
