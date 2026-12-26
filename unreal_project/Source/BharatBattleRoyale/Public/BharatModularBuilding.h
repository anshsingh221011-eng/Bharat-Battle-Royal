#pragma once

#include "CoreMinimal.h"
#include "GameFramework/Actor.h"
#include "BharatTypes.h"
#include "BharatModularBuilding.generated.h"

class UDataTable;
class UStaticMesh;
class UStaticMeshComponent;
class UBoxComponent;

/**
 * Data-driven modular building & furnished interior assembly actor.
 * Uses imported real StaticMesh assets mapped by AssetKey (exterior shell, doors,
 * windows, stairs, balconies, rooftop water tanks, and 11 furnished interior categories).
 * Includes collision validation, interactive openable doors, interior audio reverb hooks,
 * and per-instance distance culling / streaming for mobile RAM budgets.
 */
UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API ABharatModularBuilding : public AActor
{
    GENERATED_BODY()

public:
    ABharatModularBuilding();

    virtual void BeginPlay() override;
    virtual void OnConstruction(const FTransform& Transform) override;

    UFUNCTION(BlueprintCallable, CallInEditor, Category="Bharat|Building")
    void RebuildBuildingAndInterior();

    UFUNCTION(BlueprintCallable, Category="Bharat|Building")
    void SetDoorOpen(bool bOpen);

    UFUNCTION(BlueprintCallable, Category="Bharat|Building")
    void ToggleDoor();

    UFUNCTION(BlueprintPure, Category="Bharat|Building")
    bool IsDoorOpen() const { return bDoorOpen; }

    UFUNCTION(BlueprintCallable, CallInEditor, Category="Bharat|Collision")
    bool ValidateBuildingCollision(TArray<FString>& OutIssues) const;

    UFUNCTION(BlueprintPure, Category="Bharat|Building")
    int32 GetSpawnedFurnitureCount() const { return SpawnedFurnitureComponents.Num(); }

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    EBharatDistrictId DistrictId = EBharatDistrictId::OldCity;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    EBharatInteriorCategory InteriorCategory = EBharatInteriorCategory::LivingRoom;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    FName InteriorLayoutRowName;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    TObjectPtr<UDataTable> InteriorLayoutsTable;

    /** Maps logical asset keys (e.g. "Charpoy_Bed", "CeilingFan", "WoodenDoor") to real StaticMeshes. */
    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    TMap<FName, TObjectPtr<UStaticMesh>> AssetMeshLibrary;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Streaming")
    float InteriorCullDistanceCm = 8500.f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    bool bHasAccessibleRooftop = true;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    bool bDoorOpen = false;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Building")
    float DoorOpenYawDegrees = 95.f;

protected:
    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<USceneComponent> SceneRoot;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> ExteriorShellMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> RoofMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> StaircaseMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> DoorMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> BalconyMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> WaterTankMesh;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UBoxComponent> InteriorVolumeTrigger;

    UPROPERTY()
    TArray<TObjectPtr<UStaticMeshComponent>> SpawnedFurnitureComponents;

    UFUNCTION()
    void OnInteriorVolumeBeginOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
        UPrimitiveComponent* OtherComp, int32 OtherBodyIndex, bool bFromSweep, const FHitResult& SweepResult);

    UFUNCTION()
    void OnInteriorVolumeEndOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
        UPrimitiveComponent* OtherComp, int32 OtherBodyIndex);

private:
    void ClearGeneratedFurniture();
    void ApplyDoorState();
    FRotator ClosedDoorRelativeRotation = FRotator::ZeroRotator;
    bool bCapturedClosedDoorRotation = false;
};
