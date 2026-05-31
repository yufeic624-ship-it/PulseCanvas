package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.dto.HotTopicResponse;
import cn.edu.cuc.class11.service.WeiboHotTopicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hot-topics")
@CrossOrigin(origins = "*")
public class HotTopicController {

    @Autowired
    private WeiboHotTopicService weiboHotTopicService;

    @GetMapping("/weibo")
    public HotTopicResponse getWeiboHotTopics() {
        return weiboHotTopicService.fetchHotTopics();
    }
}
