# Carpet MC-injection inventory (to convert into @Mixin in the carpet module)

Source: lophine-server/carpet-module/extend/{0131,0132,0133,0134,0158} (previously baked into src/minecraft/java).



## 0131-Carpet-features.patch

MC classes touched: 281

| MC class | hunks | carpet symbols | new carpet members |
|---|---|---|---|
| `net/minecraft/server/network/ServerGamePacketListenerImpl.java` | 40 | carpet.script.CarpetEventServer.Event.PLAYER_ESCAPES_SLEEP, carpet.script.CarpetEventServer.Event.PLAYER_JUMPS.onPlayerEvent, carpet.script.CarpetEventServer.Event.PLAYER_RIDES.onMountControls, carpet | carpetEnsureBlockAckContext, carpetFinishDisconnect, carpetFinishEntityInteraction, carpetFinishSwitchToConfig, carpetFi |
| `net/minecraft/server/players/PlayerList.java` | 26 | carpet.script.CarpetEventServer.Event.PLAYER_RESPAWNS.onPlayerEvent, carpet.script.external.ScarpetChatContinuations.defer, carpet.script.external.ScarpetNativeRemovals.completion, carpet.script.exter | carpetReloadResourcesFolia, carpetRemoveAsync, carpetRemoveNative, carpetSaveFakePlayer, carpetSavePlayerForScarpet |
| `net/minecraft/server/level/ServerPlayer.java` | 25 | carpet.script.CarpetEventServer.Event.STATISTICS.onPlayerStatistic, carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetDamageContinuations.deferPaused, car | CarpetDeathDrops, carpetCompleteDamageHealth, carpetContinueQueuedHealthUpdate, carpetDeathAfterAttribution, carpetDeath |
| `net/minecraft/world/entity/LivingEntity.java` | 23 | carpet.script.external.ScarpetAttackContinuations.publishStab, carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetDamageContinuations.effectiveCooldown, ca | CarpetStabHead, carpetAfterRemovedLiving, carpetAirDrag, carpetCauseExtraKnockbackAsync, carpetDeathAfterEvent, carpetDr |
| `net/minecraft/world/entity/player/Player.java` | 20 | carpet.script.CarpetEventServer.Event.PLAYER_COLLIDES_WITH_ENTITY.onEntityHandAction, carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackCont | CarpetAttackDamage, CarpetAttackFlags, CarpetAttackHead, CarpetEnchantedHead, SourceAdmission, carpetAfterDeath, carpetA |
| `net/minecraft/world/entity/Entity.java` | 19 | carpet.script.EntityEventsGroup, carpet.script.EntityEventsGroup.Event.ON_MOVE, carpet.script.EntityEventsGroup.Event.ON_TICK, carpet.script.external.ScarpetDamageContinuations.appendNativeResult, car | carpetBeginPortalAfterRemoval, carpetFinishRemoval, carpetGetEventContainer, carpetPeekEventContainer, carpetPlayLavaHur |
| `net/minecraft/world/level/ServerExplosion.java` | 19 | carpet.script.CarpetEventServer.Event.EXPLOSION_OUTCOME.isNeeded, carpet.script.CarpetEventServer.Event.EXPLOSION_OUTCOME.onExplosion, carpet.script.external.ScarpetAttribution.Token, carpet.script.ex | CarpetImpact, addCarpetRay, carpetAcceptedImpactAsync, carpetApplyBlockInteraction, carpetAsyncImpactRange, carpetBeginE |
| `io/papermc/paper/threadedregions/ThreadedRegionizer.java` | 12 |  | carpetAddMember, carpetPinSection, carpetReleaseLease, carpetRemoveMember, carpetRetainLease, carpetUnpinSection |
| `net/minecraft/server/level/ServerLevel.java` | 12 | carpet.script.CarpetEventServer.Event.CHUNK_UNLOADED.onChunkEvent, carpet.script.CarpetEventServer.Event.LIGHTNING.isNeeded, carpet.script.CarpetEventServer.Event.LIGHTNING.onWorldEventFlag, carpet.sc | carpetAddEntityIdCounter, carpetEntityIdCounter, carpetSetEntityIdCounter |
| `net/minecraft/commands/Commands.java` | 11 | carpet.script.ScriptCommand.register, fun.bm.lophine.carpet.CarpetCommandContextContinuations.configure, fun.bm.lophine.carpet.CarpetCompatCommand.register, fun.bm.lophine.carpet.CarpetPlayerCommand.r | carpetBuildCommandsPacket |
| `ca/spottedleaf/leafprofiler/RegionizedProfiler.java` | 10 | fun.bm.lophine.carpet.CarpetProfileObserver.addCounter, fun.bm.lophine.carpet.CarpetProfileObserver.startDynamic, fun.bm.lophine.carpet.CarpetProfileObserver.startTimer, fun.bm.lophine.carpet.CarpetPr |  |
| `io/papermc/paper/threadedregions/RegionizedServer.java` | 10 | fun.bm.lophine.carpet.CarpetProfileObserver.global, fun.bm.lophine.carpet.CarpetProfileObserver.globalWorld, fun.bm.lophine.carpet.CarpetProfileService.endGlobalTick, fun.bm.lophine.carpet.CarpetProfi | nanoTime |
| `io/papermc/paper/threadedregions/RegionizedWorldData.java` | 10 | fun.bm.lophine.carpet.CarpetAsyncDisconnect.cleanupReady, fun.bm.lophine.carpet.CarpetRedstoneWireTurbo | carpetReorderBlockEntities, carpetReorderEntities |
| `io/papermc/paper/threadedregions/TickRegionScheduler.java` | 10 | fun.bm.lophine.carpet.CarpetResourceReloadCoordinator.exitRegion, fun.bm.lophine.carpet.CarpetResourceReloadCoordinator.regionsPaused, fun.bm.lophine.carpet.CarpetResourceReloadCoordinator.tryEnterReg | max, tickCommandEnabled |
| `net/minecraft/world/level/NaturalSpawner.java` | 10 | fun.bm.lophine.carpet.CarpetSpawnReporter.mockSpawns, fun.bm.lophine.carpet.CarpetSpawnReporter.scaleCap, fun.bm.lophine.carpet.CarpetSpawnReporter.spawned, fun.bm.lophine.carpet.LagFreeSpawningHelper | carpetCanSpawnPhantom, carpetGetPotentialCalculator, scaleCap |
| `net/minecraft/commands/execution/ExecutionContext.java` | 9 |  | carpetClearQueue, carpetCloseNow, carpetCompletion, carpetConfigureContinuation, carpetFail, carpetFinish, carpetSuspend |
| `net/minecraft/server/MinecraftServer.java` | 9 | carpet.script.external.ScarpetInteractionContinuations.shutdown, carpet.script.external.ScarpetNativeWork.beginDrain, carpet.script.external.ScarpetNativeWork.isDraining, carpet.script.external.Scarpe | CarpetFakePlayerManager, carpetApplyResources, carpetGetStorageSource, carpetSnapshotTags, copyOf, getCarpetFakePlayers, |
| `net/minecraft/server/commands/TickCommand.java` | 9 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.tickCommandEnabled | setFreeze |
| `net/minecraft/world/entity/item/PrimedTnt.java` | 8 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.phase, carpet.script.external.ScarpetExplosionContinuations.runOnce, carpet.script.ex |  |
| `net/minecraft/world/entity/projectile/arrow/AbstractArrow.java` | 8 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackEnchantments.Source | carpetArrowThen, carpetDoKnockbackAsync, carpetDoPostHurtEffectsAsync, carpetFinishArrowHit, carpetFinishArrowHitAsync,  |
| `net/minecraft/world/item/ItemStack.java` | 8 | carpet.script.external.ScarpetInteractionContinuations.around, carpet.script.external.ScarpetInteractionContinuations.managed, carpet.script.external.ScarpetInteractionContinuations.map, carpet.script | carpetApplyDamageTail, carpetFinishItemUse, carpetFinishUseOn, carpetHurtEnemyAsync, carpetOrgUse, carpetResumeUseOn, ca |
| `net/minecraft/world/level/block/piston/PistonBaseBlock.java` | 8 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hasQuasiSignal, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.movableBlockEntities | carpetHasNeighborSignal, carpetOwns, carpetOwnsMovement |
| `net/minecraft/world/level/block/piston/PistonMovingBlockEntity.java` | 8 | fun.bm.lophine.carpet.CarriedBlockEntityPlacement.Scope, fun.bm.lophine.carpet.CarriedBlockEntityPlacement.begin, fun.bm.lophine.carpet.CarriedBlockEntityPlacement.place | carpetGetCarriedBlockEntity, carpetPlaceCarriedBlock, carpetSetCarriedBlockEntity, carpetTick |
| `net/minecraft/world/level/block/piston/PistonStructureResolver.java` | 8 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.chainStone, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.chainStoneEnabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfi | carpetOwns |
| `net/minecraft/world/level/chunk/LevelChunkSection.java` | 8 |  | carpetIsRandomlyTicking |
| `ca/spottedleaf/moonrise/patches/chunk_system/player/RegionizedPlayerChunkLoader.java` | 7 |  | carpetNeighboursReady, carpetSendAlreadyLoadedChunks |
| `net/minecraft/server/network/config/PrepareSpawnTask.java` | 7 | carpet.script.external.ScarpetNativeWork., carpet.script.external.ScarpetNativeWork.onlyGuestFailure, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.captureNati | Object, carpetSpawnNative |
| `net/minecraft/world/entity/ExperienceOrb.java` | 7 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.xpNoCooldown | carpetAwardUnit |
| `net/minecraft/world/entity/Mob.java` | 7 | carpet.script.external.ScarpetAttackContinuations.publishHit, carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetDamageContinuations.pendingResult, carpet. | CarpetDeathEquipment, CarpetMobAttackHead, carpetDeathEquipmentNext, carpetDeathEquipmentSpawn, carpetDoHurtTargetAsync, |
| `net/minecraft/world/entity/animal/equine/AbstractHorse.java` | 7 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult, carpet.script.external.ScarpetDismountView.arm, carpet.script.ext | carpetDropHorseInventoryNext |
| `net/minecraft/server/ServerTickRateManager.java` | 6 |  | CarpetSprintTick, carpetIsDeeplyFrozen, carpetRecordSprintStarter, carpetSetDeeplyFrozen, carpetSprintStatus |
| `net/minecraft/world/level/block/RedstoneWireBlock.java` | 6 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fastRedstoneDust |  |
| `ca/spottedleaf/moonrise/patches/chunk_system/scheduling/NewChunkHolder.java` | 5 | carpet.script.external.ScarpetWorldSave.FORCE_SAVE.get | carpetFullStatusSnapshot, carpetPersistedStatusSnapshot, get |
| `net/minecraft/world/entity/ai/navigation/PathNavigation.java` | 5 | fun.bm.lophine.carpet.CarpetPathfindingLogger.start | carpetMaxPathLength |
| `net/minecraft/world/entity/boss/enderdragon/EnderDragon.java` | 5 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA | CarpetHurtPrefix, carpetDeathAdvance, carpetDeathAwardUnit, carpetDeathExperience, carpetDeathFight, carpetDeathPlayerRe |
| `net/minecraft/world/item/BlockItem.java` | 5 | carpet.script.CarpetEventServer.Event.PLAYER_PLACES_BLOCK.isNeeded, carpet.script.CarpetEventServer.Event.PLAYER_PLACES_BLOCK.onBlockPlaced, carpet.script.CarpetEventServer.Event.PLAYER_PLACING_BLOCK. | carpetPlace, carpetPlaceAfterChecks, carpetUseOn, carpetUseOnAfterPlace |
| `net/minecraft/world/level/block/entity/HopperBlockEntity.java` | 5 | carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetRuntime.hasGuestFrame, fun.bm.lophine.carpet.CarpetHopperCounters.Operations, fun.bm.lophine.carpet.CarpetHopperCounters | carpetInventoryRulesChanged, carpetNativeMove, carpetTryMoveItems, carpetUnlimitedOperations |
| `net/minecraft/server/ReloadableServerResources.java` | 4 | fun.bm.lophine.carpet.CarpetResourceReloadCoordinator.exclusive | carpetBindCommands |
| `net/minecraft/server/commands/FillCommand.java` | 4 | fun.bm.lophine.carpet.InteractionUpdateHelper.beginSuppressedUpdates, fun.bm.lophine.carpet.InteractionUpdateHelper.endSuppressedUpdates, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fillU | carpetCopyProperty, carpetSoftReplace |
| `net/minecraft/server/level/ServerPlayerGameMode.java` | 4 | carpet.script.CarpetEventServer.Event.PLAYER_INTERACTS_WITH_BLOCK.onBlockHit, carpet.script.external.ScarpetInteractionContinuations.map | carpetFinishUseItem, carpetFinishUseItemOn, carpetGetBreakingBlock, carpetGetBreakingProgress, carpetGetLevel, carpetGet |
| `net/minecraft/world/entity/EntityType.java` | 4 |  | carpetCreateWithPosition, carpetSpawnWithPosition |
| `net/minecraft/world/entity/monster/Strider.java` | 4 | carpet.script.external.ScarpetDismountView.bounds, carpet.script.external.ScarpetDismountView.poses, carpet.script.external.ScarpetDismountView.setPose, carpet.script.external.ScarpetDismountView.widt |  |
| `net/minecraft/world/entity/projectile/arrow/ThrownTrident.java` | 4 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetDamageContinuations.pendi | carpetFinishTridentHit, carpetFinishTridentHitAsync |
| `net/minecraft/world/entity/vehicle/boat/AbstractBoat.java` | 4 | carpet.script.external.ScarpetDismountView.poses, carpet.script.external.ScarpetDismountView.setPose, carpet.script.external.ScarpetDismountView.width, carpet.script.external.ScarpetDismountView.yRot |  |
| `net/minecraft/world/level/chunk/LevelChunk.java` | 4 | carpet.script.CarpetEventServer.Event.CHUNK_GENERATED.onChunkEvent, carpet.script.CarpetEventServer.Event.CHUNK_LOADED.onChunkEvent, carpet.script.external.ScarpetRuntime.FILL_SKIP_UPDATES.get, fun.bm |  |
| `ca/spottedleaf/moonrise/patches/starlight/light/StarLightInterface.java` | 3 |  | AtomicLong, carpetDrainLightStatistics, carpetSnapshotPendingTasks, newKeySet |
| `net/minecraft/commands/CommandSourceStack.java` | 3 |  | carpetSetupPrivates, carpetSnapshotSource |
| `net/minecraft/commands/arguments/ScoreHolderArgument.java` | 3 |  | CarpetNamedResult, carpetParseRaw, carpetSelector |
| `net/minecraft/commands/arguments/blocks/BlockPredicateArgument.java` | 3 | carpet.script.external.Vanilla.BlockPredicatePayload, carpet.script.value.StringValue.of, carpet.script.value.Value, carpet.script.value.ValueConversions.fromProperty | carpetPayload |
| `net/minecraft/server/level/ServerChunkCache.java` | 3 | fun.bm.lophine.carpet.CarpetSpawnReporter.beginCycle, fun.bm.lophine.carpet.CarpetSpawnReporter.finishCycle |  |
| `net/minecraft/world/damagesource/DamageSource.java` | 3 | carpet.script.external.ScarpetAttribution.data |  |
| `net/minecraft/world/entity/ai/attributes/AttributeInstance.java` | 3 |  | carpetConfiguredInteractionRange |
| `net/minecraft/world/entity/ai/behavior/warden/SonicBoom.java` | 3 | carpet.script.external.ScarpetAttackContinuations.afterDamageTarget, carpet.script.external.ScarpetAttackContinuations.pendingHitResult, carpet.script.external.ScarpetAttackContinuations.publishHit, c | carpetFinishSonicKnockback |
| `net/minecraft/world/entity/boss/enderdragon/EndCrystal.java` | 3 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.run, carpet.script.external.ScarpetExplosionContinuations.runOnce |  |
| `net/minecraft/world/entity/boss/wither/WitherBoss.java` | 3 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.phase, carpet.script.external.ScarpetExplosionContinuations.runOnce, carpet.script.ex | carpetBlueSkullRoll |
| `net/minecraft/world/entity/monster/Enderman.java` | 3 | carpet.script.external.ScarpetNativeAttackBodies.worldArea, carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeDeathLoot.carriedBlockDrops, carpet.script.exter |  |
| `net/minecraft/world/entity/npc/villager/Villager.java` | 3 | fun.bm.lophine.carpet.CarpetMessenger.c, fun.bm.lophine.carpet.CarpetMobAI.TrackingType.BREEDING, fun.bm.lophine.carpet.CarpetMobAI.TrackingType.IRON_GOLEM_SPAWNING, fun.bm.lophine.carpet.CarpetMobAI. | carpetCanReachHome, carpetInteractAi, carpetShowNearbyBeds, carpetTickAi |
| `net/minecraft/world/entity/projectile/ThrowableProjectile.java` | 3 | carpet.script.external.ScarpetNativeRemovals.thenOwner, fun.bm.lophine.carpet.CarpetTrajectoryLogger | carpetAfterRemovedProjectile |
| `net/minecraft/world/entity/projectile/hurtingprojectile/windcharge/AbstractWindCharge.java` | 3 | carpet.script.external.ScarpetExplosionActors.admitTarget, carpet.script.external.ScarpetExplosionActors.entity, carpet.script.external.ScarpetExplosionActors.hurt, carpet.script.external.ScarpetExplo |  |
| `net/minecraft/world/entity/raid/Raid.java` | 3 |  | CarpetRaidView, carpetView |
| `net/minecraft/world/entity/vehicle/minecart/AbstractMinecart.java` | 3 | carpet.script.external.ScarpetDismountView.dimensions, carpet.script.external.ScarpetDismountView.poses, carpet.script.external.ScarpetDismountView.setPose |  |
| `net/minecraft/world/level/Level.java` | 3 | carpet.script.external.ScarpetRuntime.FILL_SKIP_UPDATES.get, carpet.script.external.ScarpetRuntime.SKIP_GENERATION_CHECKS.get, fun.bm.lophine.carpet.InteractionUpdateHelper.shouldSkipUpdates |  |
| `net/minecraft/world/level/block/TntBlock.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.tntDoNotUpdate |  |
| `net/minecraft/world/level/block/entity/SculkSensorBlockEntity.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.sculkSensorRange |  |
| `net/minecraft/world/level/block/entity/StructureBlockEntity.java` | 3 | fun.bm.lophine.carpet.InteractionUpdateHelper.runWithSuppressedUpdates, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fillUpdates, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.n |  |
| `net/minecraft/world/level/dimension/end/DragonRespawnStage.java` | 3 | carpet.script.external.ScarpetDragonRespawnContinuations.beams, carpet.script.external.ScarpetDragonRespawnContinuations.run, carpet.script.external.ScarpetExplosionActors.entity, carpet.script.extern |  |
| `net/minecraft/world/level/levelgen/feature/EndSpikeFeature.java` | 3 |  |  |
| `net/minecraft/advancements/predicates/entity/EntityPredicate.java` | 2 | carpet.script.external.ScarpetEntityPredicates.matches | carpetMatchesAsync, carpetOrderedParts |
| `net/minecraft/advancements/triggers/PlayerHurtEntityTrigger.java` | 2 | carpet.script.external.ScarpetCriterionContinuations.playerHurt, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record | carpetTriggerAsync |
| `net/minecraft/commands/arguments/blocks/BlockInput.java` | 2 | fun.bm.lophine.carpet.InteractionUpdateHelper.shouldSkipUpdates | carpetGetTag |
| `net/minecraft/network/Connection.java` | 2 | fun.bm.lophine.carpet.CarpetPacketCounter.received, fun.bm.lophine.carpet.CarpetPacketCounter.sent |  |
| `net/minecraft/network/protocol/game/ServerboundSetStructureBlockPacket.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.normalizedStructureBlockLimit |  |
| `net/minecraft/server/commands/SetBlockCommand.java` | 2 | fun.bm.lophine.carpet.InteractionUpdateHelper.beginSuppressedUpdates, fun.bm.lophine.carpet.InteractionUpdateHelper.endSuppressedUpdates, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fillU |  |
| `net/minecraft/world/InteractionResult.java` | 2 | carpet.script.external.ScarpetInteractionContinuations.Plan |  |
| `net/minecraft/world/entity/EntityEquipment.java` | 2 | carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.capture | CarpetDeathEquipmentItem, carpetDropAllAsync, carpetDropNext |
| `net/minecraft/world/entity/LightningBolt.java` | 2 | fun.bm.lophine.carpet.CarpetLightningStrikes.pending, fun.bm.lophine.carpet.CarpetLightningStrikes.strike | carpetStrikeEntities |
| `net/minecraft/world/entity/ai/behavior/ChargeAttack.java` | 2 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.pendingHitResult, carpet.script.external.ScarpetAttackContinuations.postAtta | carpetDealKnockBackAsync |
| `net/minecraft/world/entity/ai/behavior/RamTarget.java` | 2 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.pendingHitResult, carpet.script.external.ScarpetAttackContinuations.postAtta | CarpetRamImpact, carpetFinishTargetRam, carpetFinishTargetRamAsync, carpetRamBlockingAsync |
| `net/minecraft/world/entity/animal/Animal.java` | 2 | carpet.script.external.ScarpetDismountView.bounds, carpet.script.external.ScarpetDismountView.poses, carpet.script.external.ScarpetDismountView.setPose |  |
| `net/minecraft/world/entity/animal/allay/Allay.java` | 2 | carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeDeathLoot.sequence, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWo |  |
| `net/minecraft/world/entity/animal/bee/Bee.java` | 2 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA | carpetFinishSting, carpetFinishStingAsync |
| `net/minecraft/world/entity/animal/equine/AbstractChestedHorse.java` | 2 | carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.capture |  |
| `net/minecraft/world/entity/item/ItemEntity.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.lightningKillsDropsFix | carpetOrgPlayerTouch |
| `net/minecraft/world/entity/monster/Creeper.java` | 2 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.run, carpet.script.external.ScarpetExplosionContinuations.runOnce, fun.bm.lophine.car | carpetReserveDragonHeadDrop |
| `net/minecraft/world/entity/monster/Guardian.java` | 2 | carpet.script.external.ScarpetNativeWork.record, fun.bm.lophine.carpet.CarpetNativeSpawns.guardian, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableSponges |  |
| `net/minecraft/world/entity/monster/Shulker.java` | 2 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult | carpetPostHurt |
| `net/minecraft/world/entity/monster/cubemob/SulfurCube.java` | 2 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.run, carpet.script.external.ScarpetExplosionContinuations.runOnce |  |
| `net/minecraft/world/entity/monster/piglin/Piglin.java` | 2 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult, carpet.script.external.ScarpetNativeDeathActors.target, carpet.sc |  |
| `net/minecraft/world/entity/monster/zombie/Zombie.java` | 2 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult, carpet.script.external.ScarpetNativeDeathActors.target, carpet.sc | carpetKilledEntityAsync, carpetPostHurt |
| `net/minecraft/world/entity/player/Inventory.java` | 2 | carpet.script.CarpetEventServer.Event.PLAYER_PICKS_UP_ITEM.isNeeded, carpet.script.CarpetEventServer.Event.PLAYER_PICKS_UP_ITEM.onItemAction, carpet.script.external.ScarpetNativeWork.capture, carpet.s |  |
| `net/minecraft/world/entity/projectile/Projectile.java` | 2 | carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetProjectileContinuations.pendingHit, carpet.script.external.Scarpe | carpetOnHitAsync |
| `net/minecraft/world/entity/projectile/ShulkerBullet.java` | 2 | carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetNativeAttackHeads.hurt, carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.S | CarpetShulkerHit, carpetOnHitEntityAsync |
| `net/minecraft/world/entity/projectile/arrow/SpectralArrow.java` | 2 | carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.ScarpetNativeDeathActors.target | carpetDoPostHurtEffectsAsync |
| `net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownEnderpearl.java` | 2 |  |  |
| `net/minecraft/world/entity/vehicle/DismountHelper.java` | 2 | carpet.script.external.ScarpetDismountView.bounds, carpet.script.external.ScarpetDismountView.collisions |  |
| `net/minecraft/world/entity/vehicle/minecart/MinecartTNT.java` | 2 | carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.ScarpetExplosionContinuations.runOnce |  |
| `net/minecraft/world/inventory/AbstractContainerMenu.java` | 2 | carpet.script.value.ScreenValue.ScarpetScreenHandlerListener, carpet.script.value.ScreenValue.ScarpetScreenHandlerListener.class | carpetScreenListeners |
| `net/minecraft/world/item/Item.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.missingTools, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.pickaxeMinedBedrock | carpetGetAttackDamageBonusAsync |
| `net/minecraft/world/item/MaceItem.java` | 2 | carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetEntityAllies.allied, carpet.script.external.ScarpetNativeAttackBodies.worldArea, carpet.script.external. | CarpetMaceVictim, CarpetSmashHead, carpetHurtEnemyAsync, carpetMacePush, carpetMaceQueryAsync, carpetMaceSelect |
| `net/minecraft/world/item/MinecartItem.java` | 2 |  |  |
| `net/minecraft/world/item/component/KineticWeapon.java` | 2 | carpet.script.external.ScarpetAttackContinuations.pendingStabResult, carpet.script.external.ScarpetAttackContinuations.sequence, carpet.script.external.ScarpetPlayerInventoryGate.deferPaused, carpet.s | carpetDamagePlayer |
| `net/minecraft/world/item/component/PiercingWeapon.java` | 2 | carpet.script.external.ScarpetAttackContinuations.pendingStabResult, carpet.script.external.ScarpetAttackContinuations.sequence, carpet.script.external.ScarpetPlayerInventoryGate.deferPaused, carpet.s | carpetAttackPlayer |
| `net/minecraft/world/item/crafting/RecipeManager.java` | 2 |  |  |
| `net/minecraft/world/item/enchantment/EnchantmentHelper.java` | 2 | carpet.script.external.ScarpetAttackEnchantments.SourceAdmission, carpet.script.external.ScarpetAttackEnchantments.equipmentDropChance, carpet.script.external.ScarpetAttackEnchantments.modifyDamage, c | carpetModifyDamageAsync, carpetModifyFallBasedDamageAsync, carpetModifyKnockbackAsync, carpetPostAttackEffectsWithItemSo |
| `net/minecraft/world/level/BaseCommandBlock.java` | 2 |  |  |
| `net/minecraft/world/level/block/BuddingAmethystBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.movableAmethyst |  |
| `net/minecraft/world/level/block/CarvedPumpkinBlock.java` | 2 |  |  |
| `net/minecraft/world/level/block/DiodeBlock.java` | 2 |  |  |
| `net/minecraft/world/level/block/DispenserBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hasQuasiSignal, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.rotatorBlock |  |
| `net/minecraft/world/level/block/DragonEggBlock.java` | 2 |  |  |
| `net/minecraft/world/level/block/LiquidBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableBlackstone, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDeepslate |  |
| `net/minecraft/world/level/block/SaplingBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.desertShrubs |  |
| `net/minecraft/world/level/block/entity/BlockEntity.java` | 2 |  | carpetSetPosition |
| `net/minecraft/world/level/block/entity/ConduitBlockEntity.java` | 2 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/level/block/state/BlockBehaviour.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.movableAmethyst, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.xpFromExplosions |  |
| `net/minecraft/world/level/dimension/end/EnderDragonFight.java` | 2 | carpet.script.external.ScarpetDragonRespawnContinuations.pending |  |
| `net/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate.java` | 2 | fun.bm.lophine.carpet.InteractionUpdateHelper.shouldSkipUpdates |  |
| `net/minecraft/world/level/storage/loot/functions/CopyCustomDataFunction.java` | 2 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetApplyTag, carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/ExplorationMapFunction.java` | 2 | carpet.script.external.ScarpetLocationPredicates.withStructureReferences, carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetRuntime.captureNativeFunction | CarpetMapDecision, carpetRunAsync |
| `net/minecraft/world/scores/Objective.java` | 2 |  | carpetSetCriterion |
| `ca/spottedleaf/moonrise/patches/chunk_system/level/entity/EntityLookup.java` | 1 | carpet.script.external.ScarpetEntityIndex.removed |  |
| `ca/spottedleaf/moonrise/patches/chunk_system/scheduling/ChunkHolderManager.java` | 1 |  |  |
| `net/minecraft/advancements/predicates/LocationPredicate.java` | 1 |  | carpetMatchesAfterPrefix, carpetMatchesBeforeStructure, carpetMatchesUnloaded |
| `net/minecraft/advancements/triggers/AnyBlockInteractionTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.anyBlock, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/BredAnimalsTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.bred, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/ChanneledLightningTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.channeled, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/CuredZombieVillagerTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.cured, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/DefaultBlockInteractionTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.defaultBlock, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/DistanceTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.distance, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/EffectsChangedTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.effects, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/EntityHurtPlayerTrigger.java` | 1 | carpet.script.external.ScarpetCriterionContinuations.playerHurtBy, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record | carpetTriggerAsync |
| `net/minecraft/advancements/triggers/FallAfterExplosionTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.fall, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/FishingRodHookedTrigger.java` | 1 | carpet.script.external.ScarpetCriterionRemainingMatchers.fished, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/ItemUsedOnLocationTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.used, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/KilledByArrowTrigger.java` | 1 | carpet.script.external.ScarpetCriterionRemainingMatchers.arrow, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/KilledTrigger.java` | 1 | carpet.script.external.ScarpetCriterionContinuations.killed, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record | carpetTriggerAsync |
| `net/minecraft/advancements/triggers/LightningStrikeTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.lightning, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/PickedUpItemTrigger.java` | 1 | carpet.script.external.ScarpetCriterionRemainingMatchers.pickedUp, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/PlayerInteractTrigger.java` | 1 | carpet.script.external.ScarpetCriterionRemainingMatchers.interacted, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/SimpleCriterionTrigger.java` | 1 | carpet.script.external.ScarpetCriterionContinuations.trigger, carpet.script.external.ScarpetCriterionContinuations.triggerNative, carpet.script.external.ScarpetLootConditions.actor, carpet.script.exte | carpetTriggerAsync, carpetTriggerNativeAsync |
| `net/minecraft/advancements/triggers/SummonedEntityTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.summoned, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/TameAnimalTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.tamed, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/TargetBlockTrigger.java` | 1 | carpet.script.external.ScarpetCriterionMatchers.target, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/advancements/triggers/TradeTrigger.java` | 1 | carpet.script.external.ScarpetCriterionRemainingMatchers.traded, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/commands/ExecutionCommandSource.java` | 1 | fun.bm.lophine.carpet.CarpetAsyncCommandResults.consumeImmediate |  |
| `net/minecraft/commands/arguments/GameProfileArgument.java` | 1 |  | carpetSelector |
| `net/minecraft/commands/arguments/blocks/BlockStateParser.java` | 1 |  |  |
| `net/minecraft/commands/arguments/selector/EntitySelector.java` | 1 |  | carpetCheckSelectorPermissions, carpetEntityUuid, carpetMatchesMovement, carpetMatchesScarpet, carpetPlayerName, carpetS |
| `net/minecraft/commands/execution/tasks/ExecuteCommand.java` | 1 | carpet.script.external.ScarpetNativeWork.observeNative, fun.bm.lophine.carpet.CarpetAsyncCommandResults.consumeImmediate, fun.bm.lophine.carpet.CarpetAsyncCommandResults.open, fun.bm.lophine.carpet.Ca |  |
| `net/minecraft/core/Direction.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.placementRotationFix |  |
| `net/minecraft/core/dispenser/DefaultDispenseItemBehavior.java` | 1 | carpet.script.external.ScarpetNativeWork.record |  |
| `net/minecraft/network/CompressionEncoder.java` | 1 |  |  |
| `net/minecraft/network/chat/SignedMessageBody.java` | 1 | fun.bm.lophine.carpet.CarpetChatCodec.chat |  |
| `net/minecraft/network/chat/SignedMessageValidator.java` | 1 |  |  |
| `net/minecraft/network/protocol/game/ClientboundAnimatePacket.java` | 1 |  |  |
| `net/minecraft/network/protocol/game/ClientboundSetPassengersPacket.java` | 1 |  |  |
| `net/minecraft/network/protocol/game/ServerboundChatCommandSignedPacket.java` | 1 | fun.bm.lophine.carpet.CarpetChatCodec.command |  |
| `net/minecraft/network/protocol/game/ServerboundChatPacket.java` | 1 | fun.bm.lophine.carpet.CarpetChatCodec.chat |  |
| `net/minecraft/network/protocol/status/ServerStatus.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.customMOTD |  |
| `net/minecraft/server/commands/DamageCommand.java` | 1 | carpet.script.external.ScarpetDamageContinuations.pendingCompletion, carpet.script.external.ScarpetRuntime.atEntityFuture, carpet.script.external.ScarpetRuntime.atGlobalFuture, fun.bm.lophine.carpet.C |  |
| `net/minecraft/server/commands/ForceLoadCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.normalizedForceloadLimit |  |
| `net/minecraft/server/commands/GameRuleCommand.java` | 1 |  |  |
| `net/minecraft/server/commands/KillCommand.java` | 1 | fun.bm.lophine.carpet.CarpetKillCommand.execute |  |
| `net/minecraft/server/commands/PerfCommand.java` | 1 | fun.bm.lophine.carpet.CarpetCommandPermissions.canUse, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.perfPermissionLevel |  |
| `net/minecraft/server/commands/StopCommand.java` | 1 |  |  |
| `net/minecraft/server/commands/SummonCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.summonNaturalLightning |  |
| `net/minecraft/server/dedicated/DedicatedPlayerList.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.simulationDistance, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.viewDistance |  |
| `net/minecraft/server/level/WorldGenRegion.java` | 1 | carpet.script.external.ScarpetRuntime.SKIP_GENERATION_CHECKS.get |  |
| `net/minecraft/server/players/CachedUserNameToIdResolver.java` | 1 |  |  |
| `net/minecraft/world/TickRateManager.java` | 1 |  |  |
| `net/minecraft/world/entity/EntityReference.java` | 1 |  | carpetCandidate, carpetLookup |
| `net/minecraft/world/entity/MobCategory.java` | 1 | fun.bm.lophine.carpet.CarpetSpawnReporter.scaleCap |  |
| `net/minecraft/world/entity/PortalProcessor.java` | 1 |  | carpetSetPortalTime |
| `net/minecraft/world/entity/SpawnPlacements.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.piglinsSpawningInBastions |  |
| `net/minecraft/world/entity/ai/Brain.java` | 1 |  | carpetGetMemories |
| `net/minecraft/world/entity/ai/gossip/GossipType.java` | 1 |  |  |
| `net/minecraft/world/entity/ai/village/poi/PoiRecord.java` | 1 |  | carpetAcquireTicket, carpetGetFreeTickets |
| `net/minecraft/world/entity/animal/fish/Pufferfish.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetDamageContinuations.pendingResult, carpet.script.external.ScarpetDamageContinuations.publishExte | carpetFinishPlayerTouch, carpetFinishTouch |
| `net/minecraft/world/entity/animal/golem/CopperGolem.java` | 1 | carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.captureNativeFunction |  |
| `net/minecraft/world/entity/animal/golem/IronGolem.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA | carpetFinishGolemAttack |
| `net/minecraft/world/entity/animal/nautilus/AbstractNautilus.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/animal/parrot/Parrot.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/animal/squid/GlowSquid.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/animal/squid/Squid.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/animal/wolf/Wolf.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/item/FallingBlockEntity.java` | 1 | carpet.script.external.ScarpetNativeRemovals.thenOwner, fun.bm.lophine.carpet.CarpetTrajectoryLogger | carpetAfterRemovedFalling |
| `net/minecraft/world/entity/monster/Monster.java` | 1 | fun.bm.lophine.carpet.CarpetStructureSpawns.surfaceSky |  |
| `net/minecraft/world/entity/monster/Zoglin.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/monster/cubemob/AbstractCubeMob.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA | carpetFinishCubeAttack |
| `net/minecraft/world/entity/monster/hoglin/Hoglin.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/monster/hoglin/HoglinBase.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA | carpetFinishHit, carpetFinishHitAsync |
| `net/minecraft/world/entity/monster/piglin/PiglinBrute.java` | 1 | carpet.script.external.ScarpetDamageContinuations.appendNativeResult, carpet.script.external.ScarpetDamageContinuations.pendingResult |  |
| `net/minecraft/world/entity/monster/zombie/ZombifiedPiglin.java` | 1 |  |  |
| `net/minecraft/world/entity/npc/villager/AbstractVillager.java` | 1 | carpet.script.external.ScarpetNativeDeaths.thenOwner |  |
| `net/minecraft/world/entity/projectile/EvokerFangs.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA |  |
| `net/minecraft/world/entity/projectile/LlamaSpit.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA |  |
| `net/minecraft/world/entity/projectile/arrow/Arrow.java` | 1 | carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.ScarpetNativeDeathActors.target | carpetDoPostHurtEffectsAsync |
| `net/minecraft/world/entity/projectile/hurtingprojectile/LargeFireball.java` | 1 | carpet.script.external.ScarpetExplosionActors.admitTarget, carpet.script.external.ScarpetExplosionActors.hurt, carpet.script.external.ScarpetExplosionContinuations.pending, carpet.script.external.Scar | tick |
| `net/minecraft/world/entity/projectile/hurtingprojectile/SmallFireball.java` | 1 | carpet.script.external.ScarpetAttackContinuations.afterDamageNativeAsync, carpet.script.external.ScarpetAttackContinuations.postAttackAdmission, carpet.script.external.ScarpetAttackContinuations.postA |  |
| `net/minecraft/world/entity/projectile/hurtingprojectile/WitherSkull.java` | 1 | carpet.script.external.ScarpetExplosionActors.admitTarget, carpet.script.external.ScarpetExplosionActors.entity, carpet.script.external.ScarpetExplosionActors.hurt, carpet.script.external.ScarpetExplo | tick |
| `net/minecraft/world/entity/vehicle/minecart/NewMinecartBehavior.java` | 1 |  |  |
| `net/minecraft/world/inventory/MerchantResultSlot.java` | 1 | carpet.script.CarpetEventServer.Event.PLAYER_TRADES.isNeeded, carpet.script.CarpetEventServer.Event.PLAYER_TRADES.onTrade |  |
| `net/minecraft/world/inventory/ShulkerBoxMenu.java` | 1 |  |  |
| `net/minecraft/world/item/EnderEyeItem.java` | 1 |  |  |
| `net/minecraft/world/item/ItemInstance.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.shulkerBoxStackSize |  |
| `net/minecraft/world/item/SpawnEggItem.java` | 1 |  |  |
| `net/minecraft/world/item/StandingAndWallBlockItem.java` | 1 | fun.bm.lophine.carpet.CarpetCreativeNoClip.active |  |
| `net/minecraft/world/item/context/UseOnContext.java` | 1 |  |  |
| `net/minecraft/world/item/slot/CompositeSlotSource.java` | 1 |  | carpetTerms |
| `net/minecraft/world/item/slot/RangeSlotSource.java` | 1 |  | carpetActualSource |
| `net/minecraft/world/item/slot/TransformedSlotSource.java` | 1 | carpet.script.external.ScarpetLootSlots.snapshot | carpetSource, carpetTransformCopies |
| `net/minecraft/world/level/block/BambooStalkBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/BarrierBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.updateSuppressionBlock | newInstance |
| `net/minecraft/world/level/block/BedBlock.java` | 1 | carpet.script.external.ScarpetExplosionContinuations.run, carpet.script.external.ScarpetInteractionContinuations.after |  |
| `net/minecraft/world/level/block/Block.java` | 1 |  |  |
| `net/minecraft/world/level/block/Blocks.java` | 1 |  |  |
| `net/minecraft/world/level/block/CactusBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/CakeBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/ChorusFlowerBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/ComparatorBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/CoralFanBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/CoralPlantBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/EnderChestBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/FlowerBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/GrowingPlantBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/HopperBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/InfestedBlock.java` | 1 | carpet.script.external.ScarpetNativeWork.record, fun.bm.lophine.carpet.CarpetNativeSpawns.infestation |  |
| `net/minecraft/world/level/block/NetherPortalBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/PoweredRailBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.normalizedRailPowerLimit |  |
| `net/minecraft/world/level/block/RepeaterBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/ShulkerBoxBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/SugarCaneBlock.java` | 1 |  |  |
| `net/minecraft/world/level/block/WoolCarpetBlock.java` | 1 | fun.bm.lophine.carpet.CarpetWoolTool.placed |  |
| `net/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity.java` | 1 |  |  |
| `net/minecraft/world/level/block/entity/BarrelBlockEntity.java` | 1 |  |  |
| `net/minecraft/world/level/block/entity/BeaconBlockEntity.java` | 1 |  |  |
| `net/minecraft/world/level/block/entity/ShulkerBoxBlockEntity.java` | 1 |  |  |
| `net/minecraft/world/level/block/state/pattern/BlockPattern.java` | 1 |  |  |
| `net/minecraft/world/level/chunk/ChunkGenerator.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.huskSpawningInTemples, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.piglinsSpawningInBastions, fun.bm.lophine.carpet.config.modules |  |
| `net/minecraft/world/level/entity/EntitySectionStorage.java` | 1 |  |  |
| `net/minecraft/world/level/gamerules/GameRules.java` | 1 |  |  |
| `net/minecraft/world/level/levelgen/blockpredicates/CombiningPredicate.java` | 1 |  |  |
| `net/minecraft/world/level/levelgen/blockpredicates/NotPredicate.java` | 1 |  | carpetPredicate |
| `net/minecraft/world/level/levelgen/feature/HugeFungusFeature.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.thickFungusGrowth |  |
| `net/minecraft/world/level/levelgen/feature/stateproviders/RandomizedIntStateProvider.java` | 1 |  | carpetApplyValue, carpetSource |
| `net/minecraft/world/level/material/FlowingFluid.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.liquidDamageDisabled |  |
| `net/minecraft/world/level/material/LavaFluid.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDeepslate |  |
| `net/minecraft/world/level/redstone/CollectingNeighborUpdater.java` | 1 |  |  |
| `net/minecraft/world/level/storage/LevelStorageSource.java` | 1 |  |  |
| `net/minecraft/world/level/storage/SavedDataStorage.java` | 1 |  | carpetScheduledWrites |
| `net/minecraft/world/level/storage/loot/FloatRangePredicate.java` | 1 |  | carpetMax, carpetMin |
| `net/minecraft/world/level/storage/loot/IntLimit.java` | 1 |  | carpetMax, carpetMin |
| `net/minecraft/world/level/storage/loot/IntRangePredicate.java` | 1 |  | carpetMax, carpetMin |
| `net/minecraft/world/level/storage/loot/LootPool.java` | 1 |  | carpetBonusRolls, carpetCondition, carpetModifier, carpetRolls |
| `net/minecraft/world/level/storage/loot/LootTable.java` | 1 | carpet.script.external.ScarpetLootTables.items, carpet.script.external.ScarpetLootTables.itemsNative | carpetGetRandomItemsAsync, carpetGetRandomItemsNativeAsync, carpetModifier, carpetRandomSequence |
| `net/minecraft/world/level/storage/loot/entries/ExpandableContainerBase.java` | 1 |  | carpetExpanded |
| `net/minecraft/world/level/storage/loot/entries/LootPoolEntryContainer.java` | 1 |  | carpetExpandRaw, carpetModifier |
| `net/minecraft/world/level/storage/loot/entries/SlotLoot.java` | 1 | carpet.script.external.ScarpetLootSlots.copies | carpetCopiesAsync |
| `net/minecraft/world/level/storage/loot/functions/CopyComponentsFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootActors.reference | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/CopyNameFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootActors.reference | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/EnchantWithLevelsFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/EnchantedCountIncreaseFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootConditions.actor, carpet.script.external.ScarpetLootNumbers.floating, carpet.script.external.ScarpetRuntime.capture | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/FillPlayerHead.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootActors.reference | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/FilteredFunction.java` | 1 | carpet.script.external.ScarpetLootFunctions.apply | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/LimitCount.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.clamp, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/LootItemConditionalFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original | carpetCondition, carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/ModifyContainerContents.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootFunctions.apply, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SequenceFunction.java` | 1 | carpet.script.external.ScarpetLootFunctions.apply, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetAttributesFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.floating, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetModifiersAsync, carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetContainerContents.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootTables.contents, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetCustomModelDataFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.floating, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureN | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetEnchantmentsFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetItemCountFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetItemDamageFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.floating, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetLoreFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootActors.reference | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetNameFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootActors.reference | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetOminousBottleAmplifierFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetRandomDyesFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/functions/SetStewEffectFunction.java` | 1 | carpet.script.external.ScarpetLootActors.original, carpet.script.external.ScarpetLootNumbers.integer, carpet.script.external.ScarpetRuntime.captureNativeFunction | carpetRunAsync |
| `net/minecraft/world/level/storage/loot/providers/nbt/ContextNbtProvider.java` | 1 | carpet.script.external.ScarpetLootActors.reference, carpet.script.external.ScarpetPredicateNbt.tag | carpetGetAsync |
| `net/minecraft/world/scores/Scoreboard.java` | 1 |  | carpetGetObjectivesByCriterion |


## 0132-Carpet-AMS-features.patch

MC classes touched: 97

| MC class | hunks | carpet symbols | new carpet members |
|---|---|---|---|
| `net/minecraft/world/entity/player/Player.java` | 8 | carpet.script.external.ScarpetNativeAttackHeads.creativeAMS, carpet.script.external.ScarpetNativeAttackHeads.eligibility, carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external |  |
| `net/minecraft/server/level/ServerPlayer.java` | 5 | fun.bm.lophine.carpet.ams.AmsManagementCommands.onRespawn, fun.bm.lophine.carpet.ams.AmsServerMessages.deathLocation, fun.bm.lophine.carpet.ams.AmsTranslations.translate, fun.bm.lophine.carpet.config. | translate |
| `net/minecraft/server/MinecraftServer.java` | 4 | fun.bm.lophine.carpet.CarpetLoggerStorage.flushAtShutdown, fun.bm.lophine.carpet.ams.AmsClientQueryCommands.stopAtShutdown, fun.bm.lophine.carpet.ams.AmsCommandPermissionLevels.apply, fun.bm.lophine.c |  |
| `net/minecraft/world/entity/Entity.java` | 4 | fun.bm.lophine.carpet.ams.AmsManagementSettings.pose, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.endPortalChunkLoadDisabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.iron |  |
| `net/minecraft/world/entity/monster/Enderman.java` | 4 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.endermanPickUpDisabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.endermanTeleportRandomlyDisabled, fun.bm.lophine.carpet.config |  |
| `net/minecraft/world/item/BundleItem.java` | 4 | carpet.script.external.ScarpetNativeWork.capture, fun.bm.lophine.carpet.ams.AmsLargeBundleContainer.menuProvider, fun.bm.lophine.carpet.ams.AmsLargeBundleContainer.open, fun.bm.lophine.carpet.ams.AmsN |  |
| `net/minecraft/world/level/block/piston/PistonBaseBlock.java` | 4 | fun.bm.lophine.carpet.ams.AmsBlockChunkLoaders.piston, fun.bm.lophine.carpet.ams.AmsManagementSettings.customMovable, fun.bm.lophine.carpet.ams.AmsManagementSettings.enabledHardness |  |
| `net/minecraft/world/level/block/state/BlockBehaviour.java` | 4 | fun.bm.lophine.carpet.ams.AmsManagementSettings.hardness, fun.bm.lophine.carpet.ams.AmsManagementSettings.hasHardness, fun.bm.lophine.carpet.ams.AmsUpdateSuppressor.neighborChanged, fun.bm.lophine.car |  |
| `net/minecraft/world/entity/LivingEntity.java` | 3 | carpet.script.external.ScarpetNativeDeathActors.currentLoot, carpet.script.external.ScarpetNativeDeathActors.loot, carpet.script.external.ScarpetNativeDeathActors.resolve, carpet.script.external.Scarp | carpetDropFromLootTableAsync, carpetFinishDeath, carpetKillCreditAsync, carpetLootPlayerAsync |
| `net/minecraft/world/entity/animal/parrot/Parrot.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.breedableParrots |  |
| `net/minecraft/world/entity/item/ItemEntity.java` | 3 | fun.bm.lophine.carpet.CarpetFakePlayer, fun.bm.lophine.carpet.ams.AmsManagementSettings.antiFire, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fakePlayerPickUpController, fun.bm.lophine.ca |  |
| `net/minecraft/world/level/block/NetherPortalBlock.java` | 3 | fun.bm.lophine.carpet.ams.AmsManagementSettings.noPortal, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.customizedNetherPortal, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.item |  |
| `net/minecraft/world/level/chunk/LevelChunk.java` | 3 | fun.bm.lophine.carpet.ams.AmsLocationTags.changed, fun.bm.lophine.carpet.ams.AmsLocationTags.scan |  |
| `net/minecraft/world/level/redstone/CollectingNeighborUpdater.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxChainUpdateDepth | carpetSimulateSkipping, carpetSuppressAfter |
| `net/minecraft/commands/Commands.java` | 2 | carpet.script.external.ScarpetNativeWork., carpet.script.external.ScarpetNativeWork.aliasDependency, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetNativeWork.recoverGu | CarpetPreparedCommands, carpetReloadCommands |
| `net/minecraft/server/level/TicketType.java` | 2 | fun.bm.lophine.carpet.ams.AmsBlockLoaderConfig.customTimeout, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.blockChunkLoaderTimeController | register |
| `net/minecraft/world/entity/boss/wither/WitherBoss.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.blueSkullController |  |
| `net/minecraft/world/entity/npc/villager/Villager.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.easyRefreshTrades, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.quickVillagerLevelUp |  |
| `net/minecraft/world/entity/projectile/ShulkerBullet.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.immuneShulkerBullet, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.shulkerHitLevitationDisabled |  |
| `net/minecraft/world/flag/FeatureFlagSet.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartEnabled |  |
| `net/minecraft/world/item/ItemStack.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.infiniteDurability, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.noEnchantedGoldenAppleEating |  |
| `net/minecraft/world/level/ServerExplosion.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.itemAntiExplosion |  |
| `net/minecraft/world/level/block/BambooStalkBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.bambooCollisionBoxDisabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickAllPlants, fun.bm.lophine.carpet.config |  |
| `net/minecraft/world/level/block/Block.java` | 2 | fun.bm.lophine.carpet.ams.AmsManagementSettings.resistance, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.blowUpEverything, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.cakeBloc |  |
| `net/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.furnaceSmeltingTimeController |  |
| `net/minecraft/world/level/block/entity/HopperBlockEntity.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hopperSuctionDisabled |  |
| `net/minecraft/world/level/dimension/end/EnderDragonFight.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.regeneratingDragonEgg | carpetDeathDirty, carpetDeathFinishKilled, carpetDeathGatewayEvent, carpetDeathGatewayPlace, carpetDeathGatewayPosition, |
| `net/minecraft/world/level/levelgen/feature/EndSpikeFeature.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preventEndSpikeRespawn | carpetSetSpikeBlock |
| `net/minecraft/world/level/levelgen/feature/HugeFungusFeature.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.foliageGenerateDisabled |  |
| `ca/spottedleaf/moonrise/patches/chunk_system/player/RegionizedPlayerChunkLoader.java` | 1 | fun.bm.lophine.carpet.ams.AmsPlayerChunkLoading.loadsChunks | loadsChunks |
| `net/minecraft/server/commands/AttributeCommand.java` | 1 | fun.bm.lophine.carpet.ams.AmsNativeRangeCommand.controlledSet, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxPlayerBlockInteractionRange, fun.bm.lophine.carpet.config.modules.GeneralComp |  |
| `net/minecraft/server/commands/GameRuleCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartEnabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartSpeed |  |
| `net/minecraft/server/level/ChunkMap.java` | 1 | fun.bm.lophine.carpet.ams.AmsPlayerChunkLoading.loadsChunks |  |
| `net/minecraft/server/level/ServerLevel.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.keepWorldTickUpdate |  |
| `net/minecraft/server/network/ServerGamePacketListenerImpl.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preventAdministratorCheat |  |
| `net/minecraft/server/players/PlayerList.java` | 1 | carpet.script.external.ScarpetNativeWork.record, fun.bm.lophine.carpet.ams.AmsPlayerJoin.join |  |
| `net/minecraft/stats/ServerRecipeBook.java` | 1 | fun.bm.lophine.carpet.ams.AmsNativeCommandEffects.owned, fun.bm.lophine.carpet.ams.AmsNativeCommandEffects.packet, fun.bm.lophine.carpet.ams.AmsNativeCommandEffects.then | carpetAddRecipeNative |
| `net/minecraft/world/entity/AgeableMob.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.noFamilyPlanning |  |
| `net/minecraft/world/entity/ExperienceOrb.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.powerfulExpMending |  |
| `net/minecraft/world/entity/Leashable.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.strongLeash |  |
| `net/minecraft/world/entity/Mob.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.superLeash |  |
| `net/minecraft/world/entity/ai/attributes/AttributeInstance.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxPlayerBlockInteractionRange, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxPlayerBlockInteractionRangeScope, fun.bm.lophine.ca | carpetConfiguredInteractionRange, carpetRefreshInteractionRange, carpetUsesGlobalInteractionRange |
| `net/minecraft/world/entity/ai/attributes/RangedAttribute.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxPlayerBlockInteractionRange, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.maxPlayerEntityInteractionRange |  |
| `net/minecraft/world/entity/ai/gossip/GossipContainer.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.sharedVillagerDiscounts |  |
| `net/minecraft/world/entity/animal/happyghast/HappyGhast.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.strongLeash |  |
| `net/minecraft/world/entity/animal/sheep/Sheep.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.jebSheepDropRandomColorWool |  |
| `net/minecraft/world/entity/boss/enderdragon/EnderDragon.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.enderDragonNoDestroyBlock |  |
| `net/minecraft/world/entity/item/PrimedTnt.java` | 1 | fun.bm.lophine.carpet.CarpetTntLogger, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.tntPowerController |  |
| `net/minecraft/world/entity/monster/zombie/ZombieVillager.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.superZombieDoctor |  |
| `net/minecraft/world/entity/npc/villager/AbstractVillager.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.superLeash |  |
| `net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownEnderpearl.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.mitePearl | carpetMitePearlRoll |
| `net/minecraft/world/entity/vehicle/minecart/AbstractMinecart.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartEnabled |  |
| `net/minecraft/world/entity/vehicle/minecart/NewMinecartBehavior.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartEnabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experimentalMinecartSpeed |  |
| `net/minecraft/world/inventory/PlayerEnderChestContainer.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.effectiveEnderChestRows |  |
| `net/minecraft/world/inventory/ShulkerBoxMenu.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.largeShulkerBox |  |
| `net/minecraft/world/inventory/Slot.java` | 1 | fun.bm.lophine.carpet.ams.AmsLargeBundleContainer, fun.bm.lophine.carpet.ams.AmsLargeBundleContainer.canInsert |  |
| `net/minecraft/world/item/BoneMealItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fertilizableSmallFlower |  |
| `net/minecraft/world/item/BucketItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.netherWaterPlacement |  |
| `net/minecraft/world/item/FireworkRocketItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.strongLeash |  |
| `net/minecraft/world/item/ItemCooldowns.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.useItemCooldownDisabled |  |
| `net/minecraft/world/item/crafting/RecipeManager.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.betterCraftableBoneBlock, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.betterCraftableDispenser, fun.bm.lophine.carpet.config.modul | carpetReloadCompatRecipes |
| `net/minecraft/world/item/crafting/ShapelessRecipe.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.craftableCarvedPumpkin | carpetCarvedPumpkinShearsRemainder |
| `net/minecraft/world/item/enchantment/Enchantment.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.superBow |  |
| `net/minecraft/world/item/trading/MerchantOffer.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.infiniteTrades |  |
| `net/minecraft/world/level/MoonPhase.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fullMoonEveryDay |  |
| `net/minecraft/world/level/NaturalSpawner.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fakePeace |  |
| `net/minecraft/world/level/block/AnvilBlock.java` | 1 | fun.bm.lophine.carpet.ams.AmsManagementSettings.anvilDisabled |  |
| `net/minecraft/world/level/block/BaseCoralPlantTypeBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.undyingCoral |  |
| `net/minecraft/world/level/block/BellBlock.java` | 1 | fun.bm.lophine.carpet.ams.AmsBlockChunkLoaders.bell |  |
| `net/minecraft/world/level/block/CactusBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickAllPlants, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickCactus |  |
| `net/minecraft/world/level/block/CakeBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.noCakeEating, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.sneakToEatCake | carpetEat, carpetNoCakeResult |
| `net/minecraft/world/level/block/CampfireBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.extinguishedCampfire |  |
| `net/minecraft/world/level/block/CarvedPumpkinBlock.java` | 1 | fun.bm.lophine.carpet.ams.AmsNativeShulkerGolem.spawn, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.shulkerGolem |  |
| `net/minecraft/world/level/block/ChorusFlowerBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickAllPlants, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickChorusFlower |  |
| `net/minecraft/world/level/block/ComposterBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.easyCompost |  |
| `net/minecraft/world/level/block/CoralBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.undyingCoral |  |
| `net/minecraft/world/level/block/DaylightDetectorBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneComponentSound |  |
| `net/minecraft/world/level/block/DragonEggBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.easyMineDragonEgg |  |
| `net/minecraft/world/level/block/EndPortalBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.endPortalChunkLoadDisabled |  |
| `net/minecraft/world/level/block/FlowerBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fertilizableSmallFlower |  |
| `net/minecraft/world/level/block/GrowingPlantBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickAllPlants, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickStem |  |
| `net/minecraft/world/level/block/NoteBlock.java` | 1 | fun.bm.lophine.carpet.ams.AmsBlockChunkLoaders.note |  |
| `net/minecraft/world/level/block/PointedDripstoneBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.safePointedDripstone |  |
| `net/minecraft/world/level/block/RedstoneWireBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneComponentSound |  |
| `net/minecraft/world/level/block/RepeaterBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneComponentSound |  |
| `net/minecraft/world/level/block/ShulkerBoxBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeShulkerBoxDropsDisabled |  |
| `net/minecraft/world/level/block/SignBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.sneakToEditSign |  |
| `net/minecraft/world/level/block/SugarCaneBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickAllPlants, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.scheduledRandomTickSugarCane |  |
| `net/minecraft/world/level/block/TripWireHookBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.stringDupeReintroduced |  |
| `net/minecraft/world/level/block/entity/BeaconBlockEntity.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.easyMaxLevelBeacon |  |
| `net/minecraft/world/level/block/entity/ShulkerBoxBlockEntity.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.largeShulkerBox | withSize |
| `net/minecraft/world/level/block/entity/SignBlockEntity.java` | 1 | fun.bm.lophine.carpet.ams.AmsLocationTags.changed |  |
| `net/minecraft/world/level/dimension/end/DragonRespawnStage.java` | 1 | carpet.script.external.ScarpetDragonRespawnContinuations.run, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preventEndSpikeRespawn |  |
| `net/minecraft/world/level/levelgen/PhantomSpawner.java` | 1 | fun.bm.lophine.carpet.ams.AmsServerMessages.phantomSpawn, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.phantomSpawnAlert |  |
| `net/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.foliageGenerateDisabled |  |
| `net/minecraft/world/level/material/FluidState.java` | 1 | fun.bm.lophine.carpet.ams.AmsManagementSettings.resistance |  |
| `net/minecraft/world/level/portal/PortalShape.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.cryingObsidianNetherPortal |  |


## 0133-Carpet-ORG-features.patch

MC classes touched: 75

| MC class | hunks | carpet symbols | new carpet members |
|---|---|---|---|
| `net/minecraft/world/item/ItemStack.java` | 26 | carpet.script.external.ScarpetInteractionContinuations.managed, carpet.script.external.ScarpetInteractionContinuations.open, carpet.script.external.ScarpetPlayerInventoryGate.paused, fun.bm.lophine.ca | carpetOrgFinishUsingItem, carpetOrgHurtAndBreak, carpetOrgHurtAndConvertOnBreak, carpetOrgInteractLivingEntity, carpetOr |
| `net/minecraft/world/level/block/entity/HopperBlockEntity.java` | 15 | fun.bm.lophine.carpet.CarpetHopperCounters.move, fun.bm.lophine.carpet.CarpetHopperCounters.moveNow, fun.bm.lophine.carpet.CarpetHopperCounters.pending, fun.bm.lophine.carpet.org.OrgGameplayHelper.shu | carpetAddItem, carpetEjectItems, carpetOrgHopperPull, carpetOrgHopperPush, carpetPushItemsTick, carpetSuckInItems |
| `net/minecraft/world/entity/LivingEntity.java` | 13 | carpet.script.external.ScarpetDamageContinuations.defer, fun.bm.lophine.carpet.CarpetFakePlayer, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.totemOfUndyingInvincibleTime, fun.bm.lophine.c | carpetApplyHurt, carpetContinueHurt, carpetOrgCompleteUsingItem, carpetOrgUseStartTime |
| `net/minecraft/core/component/PatchedDataComponentMap.java` | 12 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.components, fun.bm.lophine.carpet.org.OrgItemShadowGroups.managed, fun.bm.lophine.carpet.org.OrgItemShadowGroups.mutate |  |
| `net/minecraft/server/level/ServerPlayer.java` | 10 | carpet.script.CarpetEventServer.Event.PLAYER_FINISHED_USING_ITEM, carpet.script.external.ScarpetNativeContinuations.finishItem, carpet.script.external.ScarpetNativeWork.aliasDependency, carpet.script. | carpetCompleteUsingItem, carpetReleaseShoulderNativeAsync, carpetRespawnShoulderNativeAsync |
| `net/minecraft/server/level/ServerPlayerGameMode.java` | 7 | carpet.script.external.ScarpetInteractionContinuations.map, carpet.script.external.ScarpetInteractionContinuations.open, carpet.script.external.ScarpetNativeContinuations.breakBlock, fun.bm.lophine.ca | carpetDestroyBlock, carpetHandleBlockBreakAction, carpetScopedUseItem, carpetScopedUseItemOn, carpetTick, carpetUseItem, |
| `net/minecraft/world/entity/player/Player.java` | 6 | carpet.script.CarpetEventServer.Event.PLAYER_INTERACTS_WITH_ENTITY.isNeeded, carpet.script.CarpetEventServer.Event.PLAYER_INTERACTS_WITH_ENTITY.onEntityHandAction, carpet.script.external.ScarpetIntera | carpetAttack, carpetInteractOnEvent, carpetInteractOnNative, carpetScopedAttack, carpetScopedInteractOn |
| `net/minecraft/world/entity/player/Inventory.java` | 5 | carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetRuntime.captureNativeFunction, fun.bm.lophine.carpet.confi | CarpetDeathInventoryItem, carpetDropAllAsync, carpetDropNext, carpetOrgAdd, carpetOrgPlaceItemBackInInventory |
| `io/papermc/paper/threadedregions/RegionizedWorldData.java` | 4 | fun.bm.lophine.carpet.org.OrgHiddenBedrockSignals.consumed, fun.bm.lophine.carpet.org.OrgHiddenBedrockSignals.queued |  |
| `net/minecraft/server/MinecraftServer.java` | 4 | carpet.script.external.ScarpetNativeWork.isDraining, fun.bm.lophine.carpet.org.OrgExperienceTransfers.tick, fun.bm.lophine.carpet.org.OrgInventoryTransfers.tick, fun.bm.lophine.carpet.org.OrgPlayerMan |  |
| `net/minecraft/server/level/ServerLevel.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.blockDropsDirectlyEnterInventory, fun.bm.lophine.carpet.org.OrgBlockDropRouting.addNative, fun.bm.lophine.carpet.org.OrgBlockDropRouting.addTre | carpetAddEntityAfterBlockDrop, carpetAddFreshEntityNativeAsync, carpetAddWithUUIDNativeAsync, carpetTryAddFreshEntityWit |
| `net/minecraft/world/entity/Mob.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableMobPeacefulDespawn, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.truePeacefulMode, fun.bm.lophine.carpet.org.OrgItemShadowGr | carpetOrgPickUpItem |
| `net/minecraft/world/entity/monster/Creeper.java` | 3 | carpet.script.external.ScarpetNativeDeathActors.entity, carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.c | carpetKilledEntityPreAsync, isPowered |
| `net/minecraft/world/inventory/AnvilMenu.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.knockbackStick, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.setAnvilExperienceConsumptionLimit |  |
| `net/minecraft/world/level/block/piston/PistonBaseBlock.java` | 3 | fun.bm.lophine.carpet.org.OrgHiddenBedrockSignals.allows |  |
| `net/minecraft/commands/Commands.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.recordPlayerCommand, fun.bm.lophine.carpet.org.OrgCommandSettings.apply, fun.bm.lophine.carpet.org.OrgExperienceTransfers.register, fun.bm.loph |  |
| `net/minecraft/server/commands/TeleportCommand.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.openTpPermission |  |
| `net/minecraft/server/network/ServerGamePacketListenerImpl.java` | 2 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.actor, fun.bm.lophine.carpet.org.OrgItemShadowGroups.inventory |  |
| `net/minecraft/server/players/PlayerList.java` | 2 | carpet.script.external.ScarpetNativeRemovals.thenOwner, fun.bm.lophine.carpet.org.OrgMailService.retired, fun.bm.lophine.carpet.org.OrgNavigation.disconnected, fun.bm.lophine.carpet.org.OrgPlayerInven | carpetFinishPlayerRemoval |
| `net/minecraft/world/entity/Entity.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.climbingBoat, fun.bm.lophine.carpet.org.OrgPlayerStatusSync.removed |  |
| `net/minecraft/world/entity/item/ItemEntity.java` | 2 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.attempt, fun.bm.lophine.carpet.org.OrgItemShadowGroups.container | carpetOrgTryToMerge |
| `net/minecraft/world/entity/npc/villager/Villager.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.openVillagerInventory, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.villagerHeal, fun.bm.lophine.carpet.org.OrgVillagerMenu |  |
| `net/minecraft/world/entity/projectile/throwableitemprojectile/ThrownEnderpearl.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.notDamageEnderPearl |  |
| `net/minecraft/world/inventory/AbstractContainerMenu.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.quickShulker, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.shulkerBoxStackable, fun.bm.lophine.carpet.org.OrgGameplayHelper.without | carpetOrgClicked, carpetRedstoneSignalFromContainer |
| `net/minecraft/world/item/FireworkRocketItem.java` | 2 | fun.bm.lophine.carpet.CarpetFakePlayer, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fireworkRocketUseCooldown |  |
| `net/minecraft/world/item/TridentItem.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.riptideIgnoreConditions |  |
| `net/minecraft/world/level/block/AbstractBedBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableRespawnBlocksExplode, fun.bm.lophine.carpet.org.OrgRuleTranslations.text |  |
| `net/minecraft/world/level/block/RedstoneWireBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.simpleUpdateSkipper |  |
| `net/minecraft/world/level/block/ShulkerBoxBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.forceOpenShulkerBox, fun.bm.lophine.carpet.org.OrgRuleTranslations.text, fun.bm.lophine.carpet.org.OrgUpdateSuppression.CCE, fun.bm.lophine.car |  |
| `net/minecraft/world/level/block/TurtleEggBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.turtleEggFastHatch, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.turtleEggFastMine |  |
| `net/minecraft/world/level/block/entity/BeaconBlockEntity.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.beaconRangeExpand, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.beaconWorldHeight, fun.bm.lophine.carpet.org.OrgBeaconEffects.apply | carpetEffectBounds |
| `net/minecraft/core/dispenser/ShulkerBoxDispenseBehavior.java` | 1 | fun.bm.lophine.carpet.org.OrgUpdateSuppression.namedSuppressor |  |
| `net/minecraft/network/PacketProcessor.java` | 1 | fun.bm.lophine.carpet.org.OrgUpdateSuppression.packetFailure |  |
| `net/minecraft/server/commands/GameRuleCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.openGameRulePermission |  |
| `net/minecraft/server/commands/SeedCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.openSeedPermission |  |
| `net/minecraft/server/network/ServerCommonPacketListenerImpl.java` | 1 | fun.bm.lophine.carpet.org.OrgFinderFiles.customClick, fun.bm.lophine.carpet.org.OrgPages.customClick |  |
| `net/minecraft/server/network/config/PrepareSpawnTask.java` | 1 | fun.bm.lophine.carpet.org.OrgPlayerInventoryMenus.recoverOfflineBeforeRead | carpetStartNative |
| `net/minecraft/world/Containers.java` | 1 | fun.bm.lophine.carpet.org.OrgBlockDropRouting.scatterNative, fun.bm.lophine.carpet.org.OrgGameplayHelper.blockBreaker | carpetDropItemStackOriginal |
| `net/minecraft/world/damagesource/CombatTracker.java` | 1 | fun.bm.lophine.carpet.org.OrgRuleTranslations.text, fun.bm.lophine.carpet.org.OrgSuicideCommand.committing |  |
| `net/minecraft/world/entity/ExperienceOrb.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.experienceOrbMerge | carpetCombineDifferentValues |
| `net/minecraft/world/entity/ambient/Bat.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableBatCanSpawn |  |
| `net/minecraft/world/entity/boss/wither/WitherBoss.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableMobPeacefulDespawn |  |
| `net/minecraft/world/entity/monster/Enderman.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.staringEndermanNotAngry |  |
| `net/minecraft/world/entity/monster/piglin/PiglinAi.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.customPiglinBarteringTime |  |
| `net/minecraft/world/entity/npc/villager/AbstractVillager.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.villagerVoidTrading |  |
| `net/minecraft/world/entity/projectile/FishingHook.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableOpenOrWaterDetection |  |
| `net/minecraft/world/inventory/SmithingMenu.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.reusableSmithingTemplate |  |
| `net/minecraft/world/item/BlockItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.canMineSpawner |  |
| `net/minecraft/world/item/Item.java` | 1 | fun.bm.lophine.carpet.org.OrgQuickShulker.otherStackedOnMe, fun.bm.lophine.carpet.org.OrgQuickShulker.stackedOnOther |  |
| `net/minecraft/world/item/ItemInstance.java` | 1 | fun.bm.lophine.carpet.org.OrgGameplayHelper.allowShulkerStacking, fun.bm.lophine.carpet.org.OrgGameplayHelper.emptyContainer, fun.bm.lophine.carpet.org.OrgGameplayHelper.stackableShulker |  |
| `net/minecraft/world/item/context/UseOnContext.java` | 1 | fun.bm.lophine.carpet.org.OrgGameplayHelper.toolNoBreakActive |  |
| `net/minecraft/world/item/enchantment/Enchantment.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.damageEnchantmentCompatible, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.isDamageEnchantment, fun.bm.lophine.carpet.config.modules |  |
| `net/minecraft/world/item/enchantment/EnchantmentHelper.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.bindingCurseInvalidation |  |
| `net/minecraft/world/item/trading/Merchant.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.villagerInfiniteTrade |  |
| `net/minecraft/world/item/trading/MerchantOffer.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.villagerInfiniteTrade |  |
| `net/minecraft/world/level/BlockAndLightGetter.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.channelingIgnoresSky |  |
| `net/minecraft/world/level/Level.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.channelingIgnoresSky, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.channelingIgnoresWeather |  |
| `net/minecraft/world/level/ServerExplosion.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableWindChargeEffect |  |
| `net/minecraft/world/level/biome/Biome.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableWaterFreezes |  |
| `net/minecraft/world/level/block/Block.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.canMineSpawner, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hasSilkTouch |  |
| `net/minecraft/world/level/block/ChestBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.forceOpenChest |  |
| `net/minecraft/world/level/block/ComparatorBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.simpleUpdateSkipper |  |
| `net/minecraft/world/level/block/CrafterBlock.java` | 1 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.block, fun.bm.lophine.carpet.org.OrgItemShadowGroups.container | carpetOrgDispenseFrom |
| `net/minecraft/world/level/block/DispenserBlock.java` | 1 | carpet.script.external.ScarpetNativeWork.record, fun.bm.lophine.carpet.org.OrgItemShadowGroups.block, fun.bm.lophine.carpet.org.OrgItemShadowGroups.container | carpetOrgDispenseSelected |
| `net/minecraft/world/level/block/EnderChestBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.forceOpenChest |  |
| `net/minecraft/world/level/block/FarmlandBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.farmlandPreventStepping |  |
| `net/minecraft/world/level/block/ObserverBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.canActivatesObserver |  |
| `net/minecraft/world/level/block/RepeaterBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.simpleUpdateSkipper |  |
| `net/minecraft/world/level/block/RespawnAnchorBlock.java` | 1 | carpet.script.external.ScarpetExplosionContinuations.run, carpet.script.external.ScarpetInteractionContinuations.after, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableRespawnBlocksExp |  |
| `net/minecraft/world/level/block/SpawnerBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.canMineSpawner, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hasSilkTouch |  |
| `net/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.disableFurnaceDropExperience |  |
| `net/minecraft/world/level/block/entity/BlockEntity.java` | 1 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.observe |  |
| `net/minecraft/world/level/block/state/BlockBehaviour.java` | 1 | fun.bm.lophine.carpet.org.OrgGameplayHelper.withTool | carpetDestroyProgress |
| `net/minecraft/world/level/chunk/LevelChunk.java` | 1 | fun.bm.lophine.carpet.org.OrgItemShadowGroups.attempt, fun.bm.lophine.carpet.org.OrgItemShadowGroups.container |  |
| `net/minecraft/world/level/levelgen/PhantomSpawner.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.limitPhantomSpawn |  |


## 0134-Carpet-TIS-features.patch

MC classes touched: 135

| MC class | hunks | carpet symbols | new carpet members |
|---|---|---|---|
| `net/minecraft/world/entity/Entity.java` | 24 | carpet.script.external.ScarpetNativeRemovals.removalValue, fun.bm.lophine.carpet.CarpetTrajectoryLogger, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityMomentumLoss, fun.bm.lophine.car | carpetBeginVehicleRemoval, carpetCompleteVehicleRemoval, carpetDiscardCleanly, carpetDismountEvents, carpetEntityDismoun |
| `net/minecraft/server/level/ServerLevel.java` | 16 | carpet.script.external.ScarpetNativeDeaths.isPending, carpet.script.external.ScarpetNativeRemovals.tickPending, carpet.script.external.ScarpetNativeWork.isDraining, fun.bm.lophine.carpet.CarpetPlayerS | carpetTickChunkOnce |
| `net/minecraft/world/level/block/entity/HopperBlockEntity.java` | 10 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hopperNoItemCost, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.hopperXpCounters, fun.bm.lophine.carpet.config.modules.GeneralCompat |  |
| `net/minecraft/world/entity/Mob.java` | 9 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.undeadDontBurnInSunlight, fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.noDamage, fun.bm |  |
| `net/minecraft/server/MinecraftServer.java` | 8 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.yeetIdleMspt, fun.bm.lophine.carpet.tis.TisLifetimeTracker.reset, fun.bm.lophine.carpet.tis.TisManipulateChunks.reset, fun.bm.lophine.carpet.ti |  |
| `net/minecraft/world/entity/raid/Raid.java` | 8 | fun.bm.lophine.carpet.tis.TisRaidCommand.onCenterMoved, fun.bm.lophine.carpet.tis.TisRaidCommand.onGenerated, fun.bm.lophine.carpet.tis.TisRaidCommand.onInvalidated, fun.bm.lophine.carpet.tis.TisRaidC |  |
| `io/papermc/paper/threadedregions/RegionizedWorldData.java` | 6 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.instantBlockUpdaterReintroduced, fun.bm.lophine.carpet.tis.TisMicroTiming.Frame, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophin | carpetUpdateNeighborUpdater |
| `net/minecraft/world/entity/LivingEntity.java` | 6 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityInstantDeathRemoval, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.gazeDisguiseEquipmentExtended, fun.bm.lophine.carpet.config |  |
| `net/minecraft/world/level/portal/PortalShape.java` | 6 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.netherPortalMaxSize, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.violentNetherPortalCreation |  |
| `ca/spottedleaf/moonrise/patches/starlight/light/StarLightInterface.java` | 5 | carpet.script.external.ScarpetNativeWork.isDraining, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.lightUpdates |  |
| `net/minecraft/server/commands/TickCommand.java` | 5 | fun.bm.lophine.carpet.CarpetProfileCommand.healthEntities, fun.bm.lophine.carpet.CarpetProfileCommand.healthReport, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.normalizedTickCommandPermis |  |
| `net/minecraft/server/level/ServerPlayer.java` | 5 | fun.bm.lophine.carpet.CarpetFakePlayer, fun.bm.lophine.carpet.ams.AmsTranslations.translate, fun.bm.lophine.carpet.config.modules.FakePlayerCompatConfig.fakePlayerTicksLikeRealPlayer, fun.bm.lophine.c | translate |
| `net/minecraft/server/network/ServerGamePacketListenerImpl.java` | 5 | carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetTagQueries.Result, carpet.script.external.ScarpetTagQueries.block, fun.bm.lophine.carpet.config.modules.GeneralCompatConf |  |
| `net/minecraft/world/entity/ExperienceOrb.java` | 5 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.xpTrackingDistance, fun.bm.lophine.carpet.tis.TisLifetimeTracker.markExperienceSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun |  |
| `net/minecraft/world/entity/item/ItemEntity.java` | 5 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.itemEntitySkipMovementDisabled, fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed, fun |  |
| `net/minecraft/world/level/Level.java` | 5 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.noop, fun.bm.lophine.carpet.tis.TisMicroTiming.phase, fun.bm.lophine.carpet.tis.TisMicroTiming.setBlock |  |
| `net/minecraft/world/entity/monster/zombie/Zombie.java` | 4 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.leaderZombieSpawnWithMaxHealthDisabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.spawnBabyDecision, fun.bm.lophine.carpet.confi |  |
| `net/minecraft/world/level/block/piston/PistonBaseBlock.java` | 4 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.moveableReinforcedDeepslate, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.tntDupingFix, fun.bm.lophine.carpet.tis.TisMicroTimingMar |  |
| `net/minecraft/world/level/block/state/BlockBehaviour.java` | 4 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.explosionTool, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDragonEgg, fun.bm.lophine.carpet.config.modules.GeneralCompatC |  |
| `net/minecraft/world/level/redstone/NeighborUpdater.java` | 4 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.TisMicroTiming.noop |  |
| `net/minecraft/server/commands/EnchantCommand.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.enchantCommandNoRestriction, fun.bm.lophine.carpet.tis.TisEnchantCommand.execute | carpetEnchantTarget |
| `net/minecraft/server/dedicated/DedicatedServer.java` | 3 | fun.bm.lophine.carpet.tis.TisMicroTiming.phase |  |
| `net/minecraft/server/level/ServerChunkCache.java` | 3 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.noop, fun.bm.lophine.carpet.tis.TisMicroTiming.phase |  |
| `net/minecraft/world/entity/EntityType.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityTrackerDistance, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityTrackerInterval, fun.bm.lophine.carpet.tis.TisLifetimeTra | carpetSpawnPrecisely |
| `net/minecraft/world/entity/boss/enderdragon/EnderDragon.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDragonHead | carpetDeathDropHead, carpetDeathDropsHead, carpetDeathGameEvent, carpetDeathMove, carpetDeathRemove |
| `net/minecraft/world/entity/item/FallingBlockEntity.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.sandDupingFix |  |
| `net/minecraft/world/entity/projectile/Projectile.java` | 3 | fun.bm.lophine.carpet.CarpetCreativeNoClip.active, fun.bm.lophine.carpet.tis.TisProjectileVisualizer.constructing, fun.bm.lophine.carpet.tis.TisProjectileVisualizer.hit |  |
| `net/minecraft/world/item/EndCrystalItem.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityPlacementIgnoreCollision, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preciseEntityPlacement |  |
| `net/minecraft/world/item/MinecartItem.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityPlacementIgnoreCollision, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.minecartPlaceableOnGround, fun.bm.lophine.carpet.tis.T |  |
| `net/minecraft/world/level/NaturalSpawner.java` | 3 | fun.bm.lophine.carpet.CarpetSpawnReporter.attempted, fun.bm.lophine.carpet.CarpetSpawnReporter.mockSpawns, fun.bm.lophine.carpet.CarpetSpawnReporter.rounds, fun.bm.lophine.carpet.config.modules.Genera | carpetSample13SpawnHeight |
| `net/minecraft/world/level/ServerExplosion.java` | 3 | carpet.script.external.ScarpetAttribution.inWater, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.explosionNoEntityInfluence, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.wetExpl | carpetIgnoreExplosion, carpetWetExplosionProtects |
| `net/minecraft/world/level/block/BarrelBlock.java` | 3 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.largeBarrel |  |
| `net/minecraft/commands/arguments/blocks/BlockStateParser.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.failSoftBlockStateParsing |  |
| `net/minecraft/server/ServerFunctionManager.java` | 2 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.noop, fun.bm.lophine.carpet.tis.TisMicroTiming.phase |  |
| `net/minecraft/server/commands/TeleportCommand.java` | 2 | fun.bm.lophine.carpet.tis.TisUtilityCommands.canCheat |  |
| `net/minecraft/world/entity/AgeableMob.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.breedingCooldownDisabled, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.spawnBabyChance |  |
| `net/minecraft/world/entity/ai/goal/RunAroundLikeCrazyGoal.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeInstantTame |  |
| `net/minecraft/world/entity/animal/dolphin/Dolphin.java` | 2 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed |  |
| `net/minecraft/world/entity/animal/equine/SkeletonTrapGoal.java` | 2 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawnWithPassengers |  |
| `net/minecraft/world/entity/animal/fox/Fox.java` | 2 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed |  |
| `net/minecraft/world/entity/monster/zombie/ZombifiedPiglin.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.zombifiedPiglinDropLootIfAngryReintroduced |  |
| `net/minecraft/world/entity/player/Player.java` | 2 | carpet.script.external.ScarpetNativeAttackHeads.creative, carpet.script.external.ScarpetRuntime.captureNativeFunction, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeHitRemoveEntity |  |
| `net/minecraft/world/entity/raid/Raids.java` | 2 | fun.bm.lophine.carpet.tis.TisRaidCommand.onCreated, fun.bm.lophine.carpet.tis.TisRaidCommand.onInvalidated |  |
| `net/minecraft/world/entity/vehicle/VehicleEntity.java` | 2 |  |  |
| `net/minecraft/world/item/ArmorStandItem.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityPlacementIgnoreCollision, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preciseEntityPlacement |  |
| `net/minecraft/world/item/BoatItem.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityPlacementIgnoreCollision |  |
| `net/minecraft/world/item/SpawnEggItem.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.preciseEntityPlacement |  |
| `net/minecraft/world/level/block/Block.java` | 2 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn |  |
| `net/minecraft/world/level/block/DiodeBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.repeaterHalfDelay, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.T | getCarpetDelay |
| `net/minecraft/world/level/block/DispenserBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.dispenserNoItemCost, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.dispensersFireDragonBreath |  |
| `net/minecraft/world/level/block/DropperBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.dropperNoItemCost |  |
| `net/minecraft/world/level/block/RedstoneWireBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.dustTrapdoorReintroduced, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneDustRepeaterComparatorIgnoreUpwardsStateUpdate |  |
| `net/minecraft/world/level/block/ShulkerBoxBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeOpenContainerForcibly, fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn |  |
| `net/minecraft/world/level/block/TntBlock.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.tntIgnoreRedstoneSignal |  |
| `net/minecraft/world/level/chunk/LevelChunkSection.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDragonEgg | carpetIsRandomlyTicking, carpetRefreshRandomTicks |
| `net/minecraft/world/level/levelgen/PhantomSpawner.java` | 2 | fun.bm.lophine.carpet.ams.AmsServerMessages.phantomSpawn, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.phantomSpawnAlert, fun.bm.lophine.carpet.tis.TisEntityLifecycleLoggers.phantoms |  |
| `net/minecraft/world/level/redstone/CollectingNeighborUpdater.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.totallyNoBlockUpdate, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.event | carpetMicroSchedule |
| `net/minecraft/world/level/redstone/InstantNeighborUpdater.java` | 2 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.totallyNoBlockUpdate |  |
| `net/minecraft/world/ticks/LevelTicks.java` | 2 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.executeTick, fun.bm.lophine.carpet.tis.TisMicroTiming.noop, fun.bm.lophine.carpet.tis.TisMicroTiming.phase, fu |  |
| `ca/spottedleaf/moonrise/patches/chunk_system/level/entity/EntityLookup.java` | 1 | carpet.script.external.ScarpetEntityIndex.added, carpet.script.external.ScarpetNativeEvents.entityAdded |  |
| `io/papermc/paper/threadedregions/RegionizedServer.java` | 1 |  |  |
| `io/papermc/paper/threadedregions/RegionizedTaskQueue.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.phase |  |
| `net/minecraft/core/dispenser/DefaultDispenseItemBehavior.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn |  |
| `net/minecraft/core/dispenser/MinecartDispenseItemBehavior.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn |  |
| `net/minecraft/network/CompressionEncoder.java` | 1 | fun.bm.lophine.carpet.tis.TisSpeedTestCommand.SKIP_COMPRESSION |  |
| `net/minecraft/network/PacketEncoder.java` | 1 | fun.bm.lophine.carpet.tis.TisSpeedTestCommand.SKIP_COMPRESSION, fun.bm.lophine.carpet.tis.TisSpeedTestCommand.isDownloadPacket |  |
| `net/minecraft/network/PacketProcessor.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.packet |  |
| `net/minecraft/network/chat/SignedMessageValidator.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.yeetOutOfOrderChatKick | carpetOrderedLink |
| `net/minecraft/network/protocol/game/ServerboundChatCommandPacket.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.chatMessageLengthLimitUnlocked |  |
| `net/minecraft/server/commands/FillCommand.java` | 1 | fun.bm.lophine.carpet.CarpetCommandPermissions.canUse, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fillCommandModeEnhance |  |
| `net/minecraft/server/commands/GameModeCommand.java` | 1 | fun.bm.lophine.carpet.tis.TisUtilityCommands.canCheat |  |
| `net/minecraft/server/commands/GiveCommand.java` | 1 | fun.bm.lophine.carpet.tis.TisUtilityCommands.canCheat |  |
| `net/minecraft/server/commands/SetBlockCommand.java` | 1 | fun.bm.lophine.carpet.tis.TisUtilityCommands.canCheat |  |
| `net/minecraft/server/commands/StopCommand.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.stopCommandDoubleConfirmation | Object, carpetCanStop |
| `net/minecraft/server/commands/SummonCommand.java` | 1 | fun.bm.lophine.carpet.tis.TisUtilityCommands.canCheat |  |
| `net/minecraft/server/level/ThreadedLevelLightEngine.java` | 1 | fun.bm.lophine.carpet.CarpetProfileObserver.startDynamic, fun.bm.lophine.carpet.CarpetProfileObserver.stopTimer, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.lightUpdates, fun.bm.lophine.c | carpetWaitForPendingTasks |
| `net/minecraft/server/network/ServerCommandSuggestionsProvider.java` | 1 | fun.bm.lophine.carpet.tis.TisTickRules.filterSuggestions |  |
| `net/minecraft/util/RandomSource.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.flattenTriangularDistribution |  |
| `net/minecraft/world/Containers.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn |  |
| `net/minecraft/world/effect/InfestedMobEffect.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markStatusEffectSpawn |  |
| `net/minecraft/world/effect/OozingMobEffect.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markStatusEffectSpawn |  |
| `net/minecraft/world/entity/ai/behavior/BehaviorUtils.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markSpawn, fun.bm.lophine.carpet.tis.TisLifetimeTracker.related |  |
| `net/minecraft/world/entity/ai/goal/RemoveBlockGoal.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.turtleEggTrampledDisabled |  |
| `net/minecraft/world/entity/ai/navigation/PathNavigation.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityPathNavigationStuckDetectionUseRealTimeReintroduced |  |
| `net/minecraft/world/entity/animal/feline/Cat.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeInstantTame |  |
| `net/minecraft/world/entity/animal/parrot/Parrot.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeInstantTame |  |
| `net/minecraft/world/entity/animal/pig/Pig.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed |  |
| `net/minecraft/world/entity/animal/wolf/Wolf.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeInstantTame |  |
| `net/minecraft/world/entity/boss/wither/WitherBoss.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed |  |
| `net/minecraft/world/entity/item/PrimedTnt.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.normalizedTntFuseDuration |  |
| `net/minecraft/world/entity/monster/Creeper.java` | 1 |  |  |
| `net/minecraft/world/entity/monster/Enderman.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.removedFromCap, fun.bm.lophine.carpet.tis.TisLifetimeTracker.returnedToCap |  |
| `net/minecraft/world/entity/monster/Phantom.java` | 1 | carpet.script.external.ScarpetNativeDeathActors.target, carpet.script.external.ScarpetNativeWork.capture, carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRuntime.capture | carpetDropFromLootTableAsync |
| `net/minecraft/world/entity/monster/cubemob/AbstractCubeMob.java` | 1 |  |  |
| `net/minecraft/world/entity/monster/hoglin/Hoglin.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.spawnBabyDecision |  |
| `net/minecraft/world/entity/monster/piglin/Piglin.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.spawnBabyDecision |  |
| `net/minecraft/world/entity/monster/spider/Spider.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.spawnJockeyDecision |  |
| `net/minecraft/world/entity/npc/InventoryCarrier.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.related, fun.bm.lophine.carpet.tis.TisLifetimeTracker.removed |  |
| `net/minecraft/world/entity/projectile/throwableitemprojectile/Snowball.java` | 1 | fun.bm.lophine.carpet.tis.TisProjectileVisualizer.isVisualizer, fun.bm.lophine.carpet.tis.TisProjectileVisualizer.tick |  |
| `net/minecraft/world/entity/vehicle/boat/AbstractChestBoat.java` | 1 |  |  |
| `net/minecraft/world/entity/vehicle/minecart/AbstractMinecartContainer.java` | 1 |  |  |
| `net/minecraft/world/entity/vehicle/minecart/OldMinecartBehavior.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.minecartPickupSpeedThreshold |  |
| `net/minecraft/world/item/BlockItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.blockPlacementIgnoreEntity |  |
| `net/minecraft/world/item/BucketItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeNetherWaterPlacement |  |
| `net/minecraft/world/item/EnderEyeItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.endPortalOpenedSoundDisabled |  |
| `net/minecraft/world/item/FireworkRocketItem.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.elytraFireworkKeepLeashConnection |  |
| `net/minecraft/world/item/ItemUtils.java` | 1 | fun.bm.lophine.carpet.tis.TisLifetimeTracker.markMobDrop |  |
| `net/minecraft/world/item/ServerItemCooldowns.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeNoItemCooldown |  |
| `net/minecraft/world/level/block/BasePressurePlateBlock.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.TisMicroTiming.noop |  |
| `net/minecraft/world/level/block/ButtonBlock.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.TisMicroTiming.noop |  |
| `net/minecraft/world/level/block/ChestBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeOpenContainerForcibly |  |
| `net/minecraft/world/level/block/CommandBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.instantCommandBlock |  |
| `net/minecraft/world/level/block/ComparatorBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneDustRepeaterComparatorIgnoreUpwardsStateUpdate |  |
| `net/minecraft/world/level/block/DragonEggBlock.java` | 1 | carpet.script.external.ScarpetNativeWork.record, carpet.script.external.ScarpetRenewableDragonEgg.tick, fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.renewableDragonEgg |  |
| `net/minecraft/world/level/block/EnderChestBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.creativeOpenContainerForcibly |  |
| `net/minecraft/world/level/block/FarmlandBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.farmlandTrampledDisabled |  |
| `net/minecraft/world/level/block/LeverBlock.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.TisMicroTiming.noop |  |
| `net/minecraft/world/level/block/ObserverBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.observerNoDetection, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis |  |
| `net/minecraft/world/level/block/PoweredRailBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.updateSkippingSimulator, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet |  |
| `net/minecraft/world/level/block/RepeaterBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneDustRepeaterComparatorIgnoreUpwardsStateUpdate |  |
| `net/minecraft/world/level/block/SnowLayerBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.snowMeltMinLightLevel |  |
| `net/minecraft/world/level/block/TripWireHookBlock.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine.carpet.tis.TisMicroTiming.noop |  |
| `net/minecraft/world/level/block/TurtleEggBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.turtleEggTrampledDisabled |  |
| `net/minecraft/world/level/block/WitherRoseBlock.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.toughWitherRose |  |
| `net/minecraft/world/level/block/entity/SculkSensorBlockEntity.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.soundSuppressionSimulator, fun.bm.lophine.carpet.tis.TisSimulationRules.sound | carpetCanActivate |
| `net/minecraft/world/level/block/entity/StructureBlockEntity.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.structureBlockDoNotPreserveFluid |  |
| `net/minecraft/world/level/block/entity/vault/VaultServerData.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.vaultBlacklistDisabled |  |
| `net/minecraft/world/level/block/entity/vault/VaultSharedData.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.vaultBlacklistDisabled |  |
| `net/minecraft/world/level/block/grower/TreeGrower.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.oakBalloonPercent |  |
| `net/minecraft/world/level/block/piston/PistonStructureResolver.java` | 1 | fun.bm.lophine.carpet.tis.TisMicroTiming.pistonResult |  |
| `net/minecraft/world/level/chunk/LevelChunk.java` | 1 | fun.bm.lophine.carpet.tis.TisChunkEraseContinuations.erase | carpetEraseBlockEntitySnapshot, carpetEraseContentsAfterRemovals, carpetEraseContentsAsync, carpetEraseEntitySnapshot |
| `net/minecraft/world/level/entity/EntitySectionStorage.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.entityChunkSectionIndexXOverflowFix | carpetSafeSubset |
| `net/minecraft/world/level/material/FlowingFluid.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.fluidDestructionDisabled |  |
| `net/minecraft/world/level/redstone/DefaultRedstoneWireEvaluator.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.redstoneDustRandomUpdateOrder, fun.bm.lophine.carpet.tis.TisMicroTiming.active, fun.bm.lophine.carpet.tis.TisMicroTiming.begin, fun.bm.lophine. |  |
| `net/minecraft/world/level/redstone/ExperimentalRedstoneWireEvaluator.java` | 1 | fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.yeetUpdateSuppressionCrash |  |


## 0158-Carpet-Fixes-Remove-the-recipe-matching-stream.patch

MC classes touched: 1

| MC class | hunks | carpet symbols | new carpet members |
|---|---|---|---|
| `net/minecraft/world/item/crafting/RecipeManager.java` | 1 |  |  |
