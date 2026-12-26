#pragma once

#include "CoreMinimal.h"
#include "Engine/DataTable.h"
#include "BharatTypes.generated.h"

UENUM(BlueprintType)
enum class EBharatDistrictId : uint8
{
    TrainingArena,
    OldCity,
    RiverfrontGhats,
    ModernCity,
    Village,
    RailwayDistrict,
    IndustrialDistrict,
    ForestAndHills
};

UENUM(BlueprintType)
enum class EBharatInteriorCategory : uint8
{
    Bedroom,
    LivingRoom,
    Kitchen,
    Bathroom,
    Shop,
    Restaurant,
    Office,
    Warehouse,
    RailwayInterior,
    Apartment,
    VillageHouse
};

UENUM(BlueprintType)
enum class EBharatGraphicsTier : uint8
{
    Low,    // Android 6GB RAM
    Medium, // Android 8GB RAM
    High,   // Android 12GB RAM / Mid PC
    Ultra   // High-end Windows PC / Flagship
};

UENUM(BlueprintType)
enum class EBharatWeatherType : uint8
{
    ClearGolden,
    EveningDusk,
    MorningMist,
    MonsoonRain
};

UENUM(BlueprintType)
enum class EBharatMatchPhase : uint8
{
    WaitingForPlayers,
    Warmup,
    AerialEntry,
    Skydiving,
    Parachuting,
    FreeExploration,
    TrainingActive,
    Completed
};

UENUM(BlueprintType)
enum class EBharatScreenId : uint8
{
    Splash,
    MainLobby,
    PlayerProfile,
    CharacterPreview,
    Customization,
    ModeSelection,
    Party,
    Friends,
    Training,
    Settings,
    Loading,
    Pause,
    MatchResults,
    MapOverview
};

UENUM(BlueprintType)
enum class EBharatTrainingMedal : uint8
{
    Finisher,
    Bronze,
    Silver,
    Gold
};

UENUM(BlueprintType)
enum class EBharatSurfaceType : uint8
{
    Grass,
    Stone,
    Asphalt,
    Wood,
    Water,
    Sand,
    Metal
};

UENUM(BlueprintType)
enum class EBharatTouchLayoutPreset : uint8
{
    PhoneCompact,
    TabletWide
};

USTRUCT(BlueprintType)
struct FBharatControlButtonLayout
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Controls")
    FName ButtonId;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Controls")
    FVector2D Offset = FVector2D::ZeroVector;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Controls")
    float Scale = 1.0f;
};

USTRUCT(BlueprintType)
struct FBharatDistrictRow : public FTableRowBase
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    EBharatDistrictId DistrictId = EBharatDistrictId::OldCity;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FText DisplayName;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FText Description;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FVector WorldCenter = FVector::ZeroVector;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    float RadiusCm = 25000.f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FLinearColor AccentColor = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FName AmbientSoundCueName;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    FName ArchitectureKitTag;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="District")
    TArray<FString> RequiredAssetTags;
};

USTRUCT(BlueprintType)
struct FBharatFurniturePlacement
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FName AssetKey;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FVector LocalLocation = FVector::ZeroVector;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FRotator LocalRotation = FRotator::ZeroRotator;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FVector Scale = FVector(1.f);
};

USTRUCT(BlueprintType)
struct FBharatInteriorLayoutRow : public FTableRowBase
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    EBharatInteriorCategory Category = EBharatInteriorCategory::LivingRoom;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FName VariantId;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    FVector RoomDimensionsCm = FVector(600.f, 500.f, 320.f);

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    TArray<FBharatFurniturePlacement> FurnitureItems;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Interior")
    float StreamingCullDistanceCm = 8500.f;
};

USTRUCT(BlueprintType)
struct FBharatCosmeticRow : public FTableRowBase
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FName CosmeticId;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FText DisplayName;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FName SlotType; // Outfit, Headgear, Emote

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FLinearColor PrimaryTint = FLinearColor::White;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FLinearColor AccentTint = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Cosmetic")
    FString MeshAssetPath;
};

USTRUCT(BlueprintType)
struct FBharatTrainingCourseRow : public FTableRowBase
{
    GENERATED_BODY()

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    FName CourseId;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    FText CourseTitle;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    FText TutorialHint;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    float ParTimeSeconds = 30.f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    int32 CheckpointCount = 6;
};
