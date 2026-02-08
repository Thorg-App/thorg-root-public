import com.asgard.git.internal.resolveGitHEADorThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.junit.jupiter.api.assertThrows

class RepositoryExtensionsTest :
  DescribeSpec({

    val mockRepository = mockk<Repository>()
    val mockObjectId = mockk<ObjectId>()

    describe("resolveGitHEADorThrow") {

      context("happy case") {

        it("returns the ObjectId when the objectName can be resolved") {

          every { mockRepository.resolve("HEAD") } returns mockObjectId

          val result = mockRepository.resolveGitHEADorThrow()

          result shouldBe mockObjectId
        }
      }

      context("throw exception case") {

        it("throws an IllegalStateException when the objectName cannot be resolved") {

          every { mockRepository.resolve("HEAD") } returns null

          val exception =
            assertThrows<IllegalStateException> {
              mockRepository.resolveGitHEADorThrow()
            }

          exception.message shouldContain "Failed to resolve HEAD"
        }
      }
    }
  })
