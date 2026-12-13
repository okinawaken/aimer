package cn.nicomoe.aimer.business.notify.service.impl;

import cn.hutool.core.util.URLUtil;
import cn.nicomoe.aimer.business.notify.client.BarkClient;
import cn.nicomoe.aimer.business.notify.enums.BarkUrlWhitelistEnum;
import cn.nicomoe.aimer.business.notify.model.dto.BarkPushReqDTO;
import cn.nicomoe.aimer.business.notify.service.BarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URL;

@Service
@RequiredArgsConstructor
public class BarkServiceImpl implements BarkService {

    private final BarkClient barkClient;

    @Override
    public void push(String barkUrl, BarkPushReqDTO payload) {
        URL url = URLUtil.url(barkUrl);
        if (BarkUrlWhitelistEnum.isAllowed(url.getHost())) {
            barkClient.push(barkUrl, payload);
        }
    }
}
