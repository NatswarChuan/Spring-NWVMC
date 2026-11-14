package io.github.natswarchuan.testapp.controller;

import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.EnableNestedSubResource;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.testapp.entity.Category;

/**
 * Controller interface in test application verifying automatic dynamic proxying
 * and selective nested sub-resource navigation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@EnableNestedSubResource
@AutoRestController
public interface CategoryController extends AutoApiController<Category> {
}
