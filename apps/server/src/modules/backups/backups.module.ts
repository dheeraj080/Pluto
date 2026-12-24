import { Module } from '@nestjs/common';
import { BackupsService } from './backups.service';
import { BackupsController } from './backups.controller';
import { StorageService } from './storage/storage.service';
import { BackupsCleanupScheduler } from './backups.scheduler';
import { AuthModule } from '../auth/auth.module';
import { PlanModule } from '../plan/plan.module';

@Module({
  imports: [AuthModule, PlanModule],
  controllers: [BackupsController],
  providers: [BackupsService, StorageService, BackupsCleanupScheduler],
  exports: [BackupsService, StorageService],
})
export class BackupsModule {}
