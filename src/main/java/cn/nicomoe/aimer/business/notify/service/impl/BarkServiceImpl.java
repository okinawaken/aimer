package cn.nicomoe.aimer.business.notify.service.impl;

import cn.nicomoe.aimer.business.notify.client.BarkClient;
import cn.nicomoe.aimer.business.notify.model.dto.BarkPushReqDTO;
import cn.nicomoe.aimer.business.notify.service.BarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BarkServiceImpl implements BarkService {

    private final BarkClient barkClient;

    @Override
    public void push(String barkUrl, BarkPushReqDTO payload) {
        barkClient.push(barkUrl, payload);
    }
}