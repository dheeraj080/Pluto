import {
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import { AuthenticatedUser } from '../../common/decorators/current-user.decorator';
import { PlanService } from './plan.service';

/**
 * Restricts access to users on a paid plan with an active, unexpired
 * subscription.
 *
 * Runs after the global JwtAuthGuard, which populates request.user. Fails
 * closed if no user is attached, and delegates the entitlement decision to
 * PlanService so this guard cannot drift from the rest of the paid-feature
 * checks.
 */
@Injectable()
export class PlanGuard implements CanActivate {
  constructor(private readonly planService: PlanService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<{ user?: AuthenticatedUser }>();
    const user = request.user;

    if (!user) {
      throw new UnauthorizedException('Authentication required');
    }

    if (user.plan !== 'PAID') {
      throw new ForbiddenException('Paid plan required');
    }

    await this.planService.requirePaid(user.id);

    return true;
  }
}
