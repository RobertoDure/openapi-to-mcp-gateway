package io.mcpgateway.adapter.in.rest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the single-page admin console and its entry points. */
@Controller
public class DashboardController {

  /** The console is the product's default landing page. */
  @GetMapping("/")
  public String root() {
    return "redirect:/admin/";
  }

  @GetMapping({"/admin", "/admin/"})
  public String dashboard() {
    return "forward:/admin/index.html";
  }
}
