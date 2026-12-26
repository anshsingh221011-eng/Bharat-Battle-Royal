using UnrealBuildTool;

public class BharatBattleRoyale : ModuleRules
{
    public BharatBattleRoyale(ReadOnlyTargetRules Target) : base(Target)
    {
        PCHUsage = PCHUsageMode.UseExplicitOrSharedPCHs;

        PublicDependencyModuleNames.AddRange(new string[]
        {
            "Core",
            "CoreUObject",
            "Engine",
            "InputCore",
            "EnhancedInput",
            "UMG",
            "CommonUI",
            "CommonInput",
            "Slate",
            "SlateCore",
            "Niagara",
            "OnlineSubsystem",
            "OnlineSubsystemUtils",
            "OnlineSubsystemEOS",
            "Sockets",
            "Networking",
            "Json",
            "JsonUtilities",
            "PhysicsCore",
            "AudioMixer",
            "NavigationSystem",
            "AIModule",
            "DeveloperSettings"
        });

        PrivateDependencyModuleNames.AddRange(new string[]
        {
            "RenderCore",
            "RHI"
        });

        if (Target.bBuildEditor)
        {
            PrivateDependencyModuleNames.AddRange(new string[]
            {
                "UnrealEd"
            });
        }
    }
}
