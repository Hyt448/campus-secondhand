package com.campus.secondhand.task;

import com.campus.secondhand.service.UsersService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PunishmentExpireTask {

    private final UsersService usersService;

    public PunishmentExpireTask(UsersService usersService) {
        this.usersService = usersService;
    }

    // 每分钟检查：强制关店到期的店铺自动恢复营业
    @Scheduled(fixedDelay = 60000)
    public void recoverForceClosed() {
        usersService.autoRecoverExpiredForceClose();
    }
}
