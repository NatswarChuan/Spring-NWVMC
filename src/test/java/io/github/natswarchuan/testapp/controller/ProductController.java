package io.github.natswarchuan.testapp.controller;

import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.testapp.entity.Product;

/**
 * Controller interface in the test host application simulating developer declaration of interface and entity.
 *
 * @author NatswarChuan
 */
@AutoRestController
public interface ProductController extends AutoApiController<Product> {
}

