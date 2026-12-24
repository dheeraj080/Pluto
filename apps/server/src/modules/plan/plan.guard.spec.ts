import { ExecutionContext, ForbiddenException, UnauthorizedException } from '@nestjs/common';
import { PlanGuard } from './plan.guard';
import { PlanService } from './plan.service';

describe('PlanGuard', () => {
  const planService = { requirePaid: jest.fn() };
  const guard = new PlanGuard(planService as unknown as PlanService);

  const contextFor = (user?: { id: string; plan: string }): ExecutionContext =>
    ({
      switchToHttp: () => ({
        getRequest: () => ({ user }),
      }),
    }) as unknown as ExecutionContext;

  beforeEach(() => {
    jest.clearAllMocks();
    planService.requirePaid.mockResolvedValue(undefined);
  });

  it('rejects unauthenticated requests', async () => {
    await expect(guard.canActivate(contextFor(undefined))).rejects.toThrow(UnauthorizedException);
  });

  it('rejects free users without consulting subscription state', async () => {
    await expect(guard.canActivate(contextFor({ id: 'u1', plan: 'FREE' }))).rejects.toThrow(
      'Paid plan required',
    );
    expect(planService.requirePaid).not.toHaveBeenCalled();
  });

  it('delegates paid checks to PlanService so expired subscriptions are denied', async () => {
    await expect(guard.canActivate(contextFor({ id: 'u1', plan: 'PAID' }))).resolves.toBe(true);
    expect(planService.requirePaid).toHaveBeenCalledWith('u1');
  });

  it('propagates a subscription denial from PlanService', async () => {
    planService.requirePaid.mockRejectedValueOnce(
      new ForbiddenException('Paid plan required for this feature'),
    );

    await expect(guard.canActivate(contextFor({ id: 'u1', plan: 'PAID' }))).rejects.toThrow(
      ForbiddenException,
    );
  });
});
