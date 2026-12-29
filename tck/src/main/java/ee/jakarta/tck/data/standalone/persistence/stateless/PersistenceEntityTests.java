/*
 * Copyright (c) 2023,2026 Contributors to the Eclipse Foundation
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.WebArchive;

import ee.jakarta.tck.data.framework.junit.anno.Assertion;
import ee.jakarta.tck.data.framework.junit.anno.Persistence;
import ee.jakarta.tck.data.framework.junit.anno.Standalone;
import ee.jakarta.tck.data.standalone.persistence.Product;
import ee.jakarta.tck.data.standalone.persistence.Product.Department;
import ee.jakarta.tck.data.standalone.persistence._Product;
import jakarta.data.Order;
import jakarta.data.Sort;
import jakarta.data.constraint.Between;
import jakarta.data.exceptions.EntityExistsException;
import jakarta.data.exceptions.OptimisticLockingFailureException;
import jakarta.data.page.Page;
import jakarta.data.page.PageRequest;
import jakarta.inject.Inject;

/**
 * Execute tests with a Persistence specific entity with a repository that
 * requires read and writes (AKA not read-only)
 */
@Standalone
@Persistence
public class PersistenceEntityTests {

    @Deployment
    public static WebArchive createDeployment() {
        return ShrinkWrap.create(WebArchive.class)
                         .addClasses(Product.class,
                                     Catalog.class,
                                     Merchandise.class);
    }

    @Inject
    Catalog catalog;

    @Inject
    Merchandise merchandise;

    @Assertion(id = "133", strategy = "Use a repository method that obtains the Entity Manager.")
    public void testEntityManager() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("bicycle", 359.98, "TEST-PROD-81", Department.SPORTING_GOODS));
        catalog.save(Product.of("shin guards", 8.99, "TEST-PROD-83", Department.SPORTING_GOODS));
        catalog.save(Product.of("dishwasher", 788.10, "TEST-PROD-86", Department.APPLIANCES));
        catalog.save(Product.of("socks", 5.99, "TEST-PROD-87", Department.CLOTHING));
        catalog.save(Product.of("volleyball", 10.99, "TEST-PROD-89", Department.SPORTING_GOODS));

//        assertEquals(385.95, catalog.sumPrices(Department.CLOTHING, Department.SPORTING_GOODS), 0.001);
//        assertEquals(794.09, catalog.sumPrices(Department.CLOTHING, Department.APPLIANCES), 0.001);
    }

    @Assertion(id = "133", strategy = "Use a repository method findByIdBetween where the entity's Id attribute is named something other than id.")
    public void testIdAttributeWithDifferentName() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("apple", 1.19, "TEST-PROD-12", Department.GROCERY));
        catalog.save(Product.of("pear", 0.99, "TEST-PROD-14", Department.GROCERY));
        catalog.save(Product.of("orange", 1.09, "TEST-PROD-16", Department.GROCERY));
        catalog.save(Product.of("banana", 0.49, "TEST-PROD-17", Department.GROCERY));
        catalog.save(Product.of("plum", 0.89, "TEST-PROD-18", Department.GROCERY));

        Iterable<Product> found = catalog.findByProductNumBetween("TEST-PROD-13", "TEST-PROD-17", Order.by(Sort.asc("name")));
        Iterator<Product> it = found.iterator();
        assertTrue(it.hasNext());
        assertEquals("banana", it.next().getName());
        assertTrue(it.hasNext());
        assertEquals("orange", it.next().getName());
        assertTrue(it.hasNext());
        assertEquals("pear", it.next().getName());
        assertFalse(it.hasNext());

        assertEquals(5L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "133", strategy = "Attempt to insert an entity that already exists in the database and expect EntityExistsException.")
    public void testInsertEntityThatAlreadyExists() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        Product prod1 = catalog.add(Product.of("watermelon", 6.29, "TEST-PROD-94", Department.GROCERY));

        try {
            catalog.add(Product.of("pineapple", 1.99, "TEST-PROD-94", Department.GROCERY));
            fail("Should not be able to insert an entity that has same Id as another entity.");
        } catch (EntityExistsException x) {
            // expected
        }

        Optional<Product> result;
        result = catalog.get("TEST-PROD-94");
        assertTrue(result.isPresent());

        catalog.remove(prod1);

        result = catalog.get("TEST-PROD-94");
        assertFalse(result.isPresent());
    }

    @Assertion(id = "133", strategy = "Use a repository method with the Like keyword.")
    public void testLike() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("celery", 1.57, "TEST-PROD-31", Department.GROCERY));
        catalog.save(Product.of("mushrooms", 1.89, "TEST-PROD-32", Department.GROCERY));
        catalog.save(Product.of("carrots", 1.39, "TEST-PROD-33", Department.GROCERY));

        List<Product> found = catalog.findByNameLike("%r_o%");
        assertEquals(List.of("carrots", "mushrooms"),
                found.stream().map(Product::getName).sorted().collect(Collectors.toList()));

        assertEquals(3L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "119", strategy = "Ensure that this test is only run when provider supports persistence entities")
    public void testNotRunOnNOSQL() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        List<Product> products = new ArrayList<>();
        products.add(Product.of("pen", 2.50, "TEST-PROD-01"));
        products.add(Product.of("pencil", 1.25, "TEST-PROD-02"));
        products.add(Product.of("marker", 3.00, "TEST-PROD-03"));
        products.add(Product.of("calculator", 15.00, "TEST-PROD-04"));
        products.add(Product.of("ruler", 2.00, "TEST-PROD-05"));

        products.stream().forEach(product -> catalog.save(product));

        long countExpensive = catalog.countByPriceGreaterThanEqual(2.99);
        assertEquals(2L, countExpensive, "Expected two products to be more than 3.00");

        assertEquals(5L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "133", strategy = "Life cycle methods to insert, update, and delete multiple entities.")
    public void testMultipleInsertUpdateDelete() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        Product[] added = catalog.addMultiple(Product.of("blueberries", 2.49, "TEST-PROD-95", Department.GROCERY),
                Product.of("strawberries", 2.29, "TEST-PROD-96", Department.GROCERY),
                Product.of("raspberries", 2.39, "TEST-PROD-97", Department.GROCERY));

        assertEquals(3, added.length);

        // The position of resulting entities must match the parameter
        assertEquals("blueberries", added[0].getName());
        assertEquals("TEST-PROD-95", added[0].getProductNum());
        assertEquals(2.49, added[0].getPrice(), 0.001);
        assertEquals(Set.of(Department.GROCERY), added[0].getDepartments());
        Product blueberries = added[0];

        assertEquals("strawberries", added[1].getName());
        assertEquals("TEST-PROD-96", added[1].getProductNum());
        assertEquals(2.29, added[1].getPrice(), 0.001);
        assertEquals(Set.of(Department.GROCERY), added[1].getDepartments());
        Product strawberries = added[1];

        assertEquals("raspberries", added[2].getName());
        assertEquals("TEST-PROD-97", added[2].getProductNum());
        assertEquals(2.39, added[2].getPrice(), 0.001);
        assertEquals(Set.of(Department.GROCERY), added[2].getDepartments());
        Product raspberries = added[2];

        strawberries.setPrice(1.99);
        raspberries.setPrice(2.34);
        Product[] modified = catalog.modifyMultiple(raspberries, strawberries);
        assertEquals(2, modified.length);

        assertEquals("raspberries", modified[0].getName());
        assertEquals("TEST-PROD-97", modified[0].getProductNum());
        assertEquals(2.34, modified[0].getPrice(), 0.001);
        assertEquals(Set.of(Department.GROCERY), modified[0].getDepartments());
        raspberries = modified[0];

        assertEquals("strawberries", modified[1].getName());
        assertEquals("TEST-PROD-96", modified[1].getProductNum());
        assertEquals(1.99, modified[1].getPrice(), 0.001);
        assertEquals(Set.of(Department.GROCERY), modified[1].getDepartments());
        strawberries = modified[1];

        // Attempt to remove entities that do not exist in the database
        try {
            catalog.removeMultiple(Product.of("blackberries", 2.59, "TEST-PROD-98", Department.GROCERY),
                    Product.of("gooseberries", 2.79, "TEST-PROD-99", Department.GROCERY));
            fail("OptimisticLockingFailureException must be raised because the entities are not found for deletion.");
        } catch (OptimisticLockingFailureException x) {
            // expected
        }

        // Remove only the entities that actually exist in the database
        catalog.removeMultiple(strawberries, blueberries, raspberries);

        Iterable<Product> remaining = catalog.findByProductNumBetween("TEST-PROD-95", "TEST-PROD-99", Order.by());
        assertFalse(remaining.iterator().hasNext());
    }

    @Assertion(id = "133", strategy = "Use a repository method with the Null keyword.")
    public void testNull() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("spinach", 2.28, "TEST-PROD-51", Department.GROCERY));
        catalog.save(Product.of("broccoli", 2.49, "TEST-PROD-52", Department.GROCERY));
        catalog.save(Product.of("rhubarb", null, "TEST-PROD-53", Department.GROCERY));
        catalog.save(Product.of("potato", 0.79, "TEST-PROD-54", Department.GROCERY));

        Collection<Product> found = catalog.findByPriceNull();

        assertEquals(1, found.size());
        assertEquals("rhubarb", found.iterator().next().getName());

        assertEquals(List.of("spinach", "potato"),
                catalog.findByPriceNotNullAndPriceLessThanEqual(2.30)
                        .map(Product::getName)
                        .collect(Collectors.toList()));

        assertEquals(4L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "1649", strategy = """
            Obtain a Page of results within a transaction that is
            started and committed by @Transactional. Access the content
            of the Page outside of the transaction.""")
    public void testPageUsableOutsideOfTransactional() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        merchandise.save(Product.of("stud finder", 24.99, "TEST-PROD-20",
                         Department.TOOLS));
        merchandise.save(Product.of("embroidery hoop", 3.49, "TEST-PROD-21",
                         Department.CRAFTS));
        merchandise.save(Product.of("nightstand", 89.00, "TEST-PROD-22",
                         Department.FURNITURE));
        merchandise.save(Product.of("bathrobe", 39.95, "TEST-PROD-23",
                         Department.CLOTHING));
        merchandise.save(Product.of("bar stool", 54.50, "TEST-PROD-24",
                         Department.FURNITURE));
        merchandise.save(Product.of("olive oil", 8.79, "TEST-PROD-25",
                         Department.GROCERY));
        merchandise.save(Product.of("desk organizer", 12.99, "TEST-PROD-26",
                         Department.OFFICE));
        merchandise.save(Product.of("ottoman", 64.25, "TEST-PROD-27",
                         Department.FURNITURE));
        merchandise.save(Product.of("utility knife", 6.49, "TEST-PROD-28",
                         Department.TOOLS));

        Page<Product> page1 = merchandise.withIds(Between.bounds("TEST-PROD-21",
                                                                 "TEST-PROD-29"),
                                                  Order.by(_Product.name.asc()),
                                                  PageRequest.ofSize(5));

        assertEquals(List.of("bar stool",
                             "bathrobe",
                             "desk organizer",
                             "embroidery hoop",
                             "nightstand"),
                     page1.stream()
                          .map(Product::getName)
                          .toList());

        Page<Product> page2 = merchandise.withIds(Between.bounds("TEST-PROD-21",
                                                  "TEST-PROD-29"),
                                                  Order.by(_Product.name.asc()),
                                                  page1.nextPageRequest());

        assertEquals(List.of("olive oil",
                             "ottoman",
                             "utility knife"),
                     page2.stream()
                          .map(Product::getName)
                          .toList());

        assertEquals(9L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "133", strategy = "Use a repository method that is annotated with Query and includes JPQL with named parameters.")
    public void testQueryWithNamedParameters() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("tape measure", 7.29, "TEST-PROD-61", Department.TOOLS));
        catalog.save(Product.of("pry bar", 4.39, "TEST-PROD-62", Department.TOOLS));
        catalog.save(Product.of("hammer", 8.59, "TEST-PROD-63", Department.TOOLS));
        catalog.save(Product.of("adjustable wrench", 4.99, "TEST-PROD-64", Department.TOOLS));
        catalog.save(Product.of("framing square", 9.88, "TEST-PROD-65", Department.TOOLS));
        catalog.save(Product.of("rasp", 6.79, "TEST-PROD-66", Department.TOOLS));

        Stream<Product> found = catalog.withTaxBetween(0.4, 0.6, 0.08125);

        assertEquals(List.of("adjustable wrench", "rasp", "tape measure"),
                found.map(Product::getName).collect(Collectors.toList()));

        assertEquals(6L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }

    @Assertion(id = "133", strategy = "Use a repository method that is annotated with Query and includes JPQL with positional parameters.")
    public void testQueryWithPositionalParameters() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        catalog.save(Product.of("sweater", 23.88, "TEST-PROD-71", Department.CLOTHING));
        catalog.save(Product.of("toothpaste", 2.39, "TEST-PROD-72", Department.PHARMACY, Department.GROCERY));
        catalog.save(Product.of("chisel", 5.99, "TEST-PROD-73", Department.TOOLS));
        catalog.save(Product.of("computer", 1299.50, "TEST-PROD-74", Department.ELECTRONICS, Department.OFFICE));
        catalog.save(Product.of("sunblock", 5.98, "TEST-PROD-75", Department.PHARMACY, Department.SPORTING_GOODS, Department.GARDEN));
        catalog.save(Product.of("basketball", 14.88, "TEST-PROD-76", Department.SPORTING_GOODS));
        catalog.save(Product.of("baseball cap", 12.99, "TEST-PROD-77", Department.SPORTING_GOODS, Department.CLOTHING));

        List<Product> found = catalog.findByNameLengthAndPriceBelow(10, 100.0);

        assertEquals(List.of("basketball", "toothpaste"),
                found.stream().map(Product::getName).collect(Collectors.toList()));

        found = catalog.findByNameLengthAndPriceBelow(8, 1000.0);

        assertEquals(List.of("sunblock"),
                found.stream().map(Product::getName).collect(Collectors.toList()));

        assertEquals(7L, catalog.deleteByProductNumLike("TEST-PROD-%"));

    }

    @Assertion(id = "133", strategy = "Insert, update, and delete an entity with a generated version.")
    public void testVersionedInsertUpdateDelete() {
        catalog.deleteByProductNumLike("TEST-PROD-%");

        Product prod1 = catalog.add(Product.of("zucchini", 1.49, "TEST-PROD-91", Department.GROCERY));
        Product prod2 = catalog.add(Product.of("cucumber", 1.29, "TEST-PROD-92", Department.GROCERY));

        long prod1InitialVersion = prod1.getVersionNum();
        long prod2InitialVersion = prod2.getVersionNum();

        prod1.setPrice(1.59);
        prod1 = catalog.modify(prod1);

        prod2.setPrice(1.39);
        prod2 = catalog.modify(prod2);

        // Expect version number to change when modified
        assertNotEquals(prod1InitialVersion, prod1.getVersionNum());
        assertNotEquals(prod2InitialVersion, prod2.getVersionNum());

        long prod1SecondVersion = prod1.getVersionNum();

        prod1.setPrice(1.54);
        prod1 = catalog.modify(prod1);

        assertNotEquals(prod1SecondVersion, prod1.getVersionNum());
        assertNotEquals(prod1InitialVersion, prod1.getVersionNum());

        // Update must not be made when the version does not match:
        prod2.setVersionNum(prod2InitialVersion);
        prod2.setPrice(1.34);
        try {
            catalog.modify(prod2);
            fail("Must raise OptimisticLockingFailureException for entity instance with old version.");
        } catch (OptimisticLockingFailureException x) {
            // expected
        }

        catalog.remove(prod1);

        Optional<Product> found = catalog.get("TEST-PROD-91");
        assertFalse(found.isPresent());

        try {
            catalog.remove(prod1); // already removed
            fail("Must raise OptimisticLockingFailureException for entity that was already removed from the database.");
        } catch (OptimisticLockingFailureException x) {
            // expected
        }

        prod2.setVersionNum(prod2InitialVersion);
        try {
            catalog.remove(prod2); // still at old version
            fail("Must raise OptimisticLockingFailureException for entity with non-matching version.");
        } catch (OptimisticLockingFailureException x) {
            // expected
        }

        assertEquals(1L, catalog.deleteByProductNumLike("TEST-PROD-%"));
    }
}
