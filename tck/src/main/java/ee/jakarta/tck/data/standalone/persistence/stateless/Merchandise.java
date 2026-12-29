/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0, which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the
 * Eclipse Public License v. 2.0 are satisfied: GNU General Public License,
 * version 2 with the GNU Classpath Exception, which is available at
 * https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 */
package ee.jakarta.tck.data.standalone.persistence.stateless;

import static jakarta.data.repository.By.ID;

import ee.jakarta.tck.data.standalone.persistence.Product;
import jakarta.data.Order;
import jakarta.data.constraint.Between;
import jakarta.data.page.Page;
import jakarta.data.page.PageRequest;
import jakarta.data.repository.BasicRepository;
import jakarta.data.repository.By;
import jakarta.data.repository.Find;
import jakarta.data.repository.Repository;
import jakarta.transaction.Transactional;

/**
 * A stateless repository that has a method annotated Transactional
 */
@Repository
public interface Merchandise extends BasicRepository<Product, String> {

    @Find
    @Transactional
    Page<Product> withIds(@By(ID) Between<String> range,
                          Order<Product> sortBy,
                          PageRequest pageReq);
}
