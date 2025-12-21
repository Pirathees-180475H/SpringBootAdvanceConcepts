package com.advance.springboot.controller;

import com.advance.springboot.dto.Comment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;

@Controller // this not a rest controller so API is tries to return a view
public class CommentsController {
    private static final Logger logger = LoggerFactory.getLogger(CommentsController.class);

    //In memory list for demo
    private final List<Comment> comments = new ArrayList<>();

    @GetMapping("/comments")
    public String viewComments(Model model) {
        logger.debug("Controller:viewComments");
        model.addAttribute("comments", comments);
        return "comments";
    }

    @PostMapping("/comments")
    public String addComment(@RequestParam String text) {
        comments.add(new Comment(text)); // ❌ No sanitization
        return "redirect:/comments";
    }
}
